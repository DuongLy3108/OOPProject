package rendering;

import entities.monsters.TrainingMonster;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.WeakHashMap;
import javax.imageio.ImageIO;

public final class MonsterRenderer {
    private static final VariantAssets[] VARIANTS = {
            // 0: Normal Monster — nhịp bước và vung chùy tiêu chuẩn
            VariantAssets.load("/res/monsters/normal-monster", "/res/monsters/normal-monster.png", 10, 9),
            // 1: Speed Monster — chạy nhanh và chém dao găm dứt khoát hơn
            VariantAssets.load("/res/monsters/speed-monster", "/res/monsters/speed-monster.png", 6, 7),
            // 2: Mini-Boss / Giant — bước chân nặng nề và vung chùy chậm, có lực
            VariantAssets.load("/res/monsters/mini-boss", "/res/monsters/mini-boss.png", 13, 11)
    };

    private static final int HIT_DURATION = 8;
    private static final Map<TrainingMonster, HitState> HIT_STATES = new WeakHashMap<>();

    private record VariantAssets(
            BufferedImage staticSprite,
            BufferedImage staticFlash,
            BufferedImage[] moveFrames,
            BufferedImage[] moveFlash,
            BufferedImage[] attackFrames,
            BufferedImage[] attackFlash,
            int moveFrameTicks,
            int attackFrameTicks) {

        static VariantAssets load(String folder, String staticPath, int moveTicks, int attackTicks) {
            BufferedImage staticImg = trim(MonsterRenderer.load(staticPath));
            // Cắt riêng bộ move và attack để chân quái luôn chạm sát mặt đất khi di chuyển
            BufferedImage[] move = trimSequence(
                    MonsterRenderer.load(folder + "/move-1.png"),
                    MonsterRenderer.load(folder + "/move-2.png"),
                    MonsterRenderer.load(folder + "/move-3.png"),
                    MonsterRenderer.load(folder + "/move-4.png"),
                    MonsterRenderer.load(folder + "/move-5.png")
            );
            BufferedImage[] attack = trimSequence(
                    MonsterRenderer.load(folder + "/attack-1.png"),
                    MonsterRenderer.load(folder + "/attack-2.png"),
                    MonsterRenderer.load(folder + "/attack-3.png"),
                    MonsterRenderer.load(folder + "/attack-4.png"),
                    MonsterRenderer.load(folder + "/attack-5.png")
            );
            return new VariantAssets(
                    staticImg,
                    createFlashSprite(staticImg),
                    move,
                    createFlashSequence(move),
                    attack,
                    createFlashSequence(attack),
                    moveTicks,
                    attackTicks
            );
        }
    }

    private static final class HitState {
        int lastHp;
        int hitTicks;
        int lastTick;

        HitState(int initialHp, int initialTick) {
            this.lastHp = initialHp;
            this.hitTicks = 0;
            this.lastTick = initialTick;
        }
    }

    private MonsterRenderer() { }

    public static void draw(Graphics graphics, TrainingMonster monster, int animationTick) {
        if (monster == null || monster.isDead()) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            HitState hitState = HIT_STATES.computeIfAbsent(monster, m -> new HitState(m.getHp(), animationTick));
            if (monster.getHp() < hitState.lastHp) {
                hitState.hitTicks = HIT_DURATION;
            }
            hitState.lastHp = monster.getHp();
            if (hitState.hitTicks > 0 && animationTick != hitState.lastTick) {
                hitState.hitTicks--;
            }
            hitState.lastTick = animationTick;

            double hitProgress = (double) hitState.hitTicks / HIT_DURATION;
            int knockback = hitState.hitTicks > 0
                    ? (int) Math.round(hitProgress * (monster.isMiniBoss() ? 5.0 : 9.0)) : 0;
            int shake = hitState.hitTicks > 0
                    ? (hitState.hitTicks % 2 == 0 ? 1 : -1) * (int) Math.ceil(hitProgress * 3.0) : 0;
            int hitOffsetX = knockback + shake;

            boolean bossVariant = monster.isMiniBoss() || monster.isGiant();
            int variantIdx = bossVariant ? 2 : monster.isFast() ? 1 : 0;
            VariantAssets assets = VARIANTS[variantIdx];

            boolean hasAttackAnim = monster.isAttacking() && assets.attackFrames().length > 0;
            boolean hasMoveAnim = !monster.isAttacking() && assets.moveFrames().length > 0;
            boolean hasAnim = hasAttackAnim || hasMoveAnim;

            BufferedImage sprite;
            BufferedImage flashSprite;
            if (hasAttackAnim) {
                int idx = Math.floorMod(animationTick / assets.attackFrameTicks(), assets.attackFrames().length);
                sprite = assets.attackFrames()[idx];
                flashSprite = assets.attackFlash()[idx];
            } else if (hasMoveAnim) {
                int idx = Math.floorMod(animationTick / assets.moveFrameTicks(), assets.moveFrames().length);
                sprite = assets.moveFrames()[idx];
                flashSprite = assets.moveFlash()[idx];
            } else {
                sprite = assets.staticSprite();
                flashSprite = assets.staticFlash();
            }

            int cx = monster.getX() + monster.getWidth() / 2;
            int feet = monster.getY() + monster.getHeight();
            int bob = (hasAnim || monster.isAttacking())
                    ? 0 : (int) Math.round(Math.sin(animationTick * 0.42) * 2);
            int lunge = (!hasAnim && monster.isAttacking())
                    ? ((animationTick / 6) % 2 == 0 ? -4 : -1) : 0;

            g.setColor(new Color(15, 22, 26, 95));
            int shadowW = monster.isMiniBoss() ? 68 : monster.isGiant() ? 60 : 44;
            g.fillOval(cx - shadowW / 2 + knockback / 2, feet - 6, shadowW, 11);

            int topY;
            if (sprite != null) {
                double maxW = maxSpriteWidth(monster, hasAttackAnim, hasMoveAnim);
                double maxH = maxSpriteHeight(monster, hasAttackAnim, hasMoveAnim);
                double scale = Math.min(maxW / sprite.getWidth(), maxH / sprite.getHeight());
                int w = Math.max(1, (int) Math.round(sprite.getWidth() * scale));
                int h = Math.max(1, (int) Math.round(sprite.getHeight() * scale));
                int forwardOffset = hasAttackAnim ? (monster.isMiniBoss() ? -8 : monster.isGiant() ? -6 : -4) : 0;
                int drawX = cx - w / 2 + lunge + forwardOffset + hitOffsetX;
                int drawY = feet - h + bob;

                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g.drawImage(sprite, drawX, drawY, w, h, null);

                if (hitState.hitTicks > 0 && flashSprite != null) {
                    Composite before = g.getComposite();
                    float flashAlpha = Math.min(0.85f, (float) hitProgress * 0.9f);
                    g.setComposite(AlphaComposite.SrcOver.derive(flashAlpha));
                    g.drawImage(flashSprite, drawX, drawY, w, h, null);
                    g.setComposite(before);
                }

                topY = drawY;
            } else {
                drawFallback(g, monster, animationTick, hitOffsetX, hitState.hitTicks > 0);
                topY = monster.getY();
            }

            int barWidth = monster.isMiniBoss() ? 64 : monster.isGiant() ? 52 : 38;
            int barX = cx - barWidth / 2 + knockback / 2;
            int barY = topY - 9;
            g.setColor(new Color(20, 22, 28, 220));
            g.fillRoundRect(barX - 1, barY - 1, barWidth + 2, 6, 4, 4);
            g.setColor(monster.isMiniBoss() ? new Color(248, 166, 62)
                    : monster.isGiant() ? new Color(224, 96, 148) : new Color(226, 92, 96));
            int fillW = Math.max(0, (int) Math.round((double) barWidth * monster.getHp() / monster.getMaxHp()));
            g.fillRoundRect(barX, barY, fillW, 4, 3, 3);

            if (monster.isMiniBoss()) {
                g.setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 9));
                String tag = "MINI-BOSS";
                int tw = g.getFontMetrics().stringWidth(tag);
                g.setColor(new Color(24, 16, 12, 210));
                g.fillRoundRect(cx - tw / 2 - 4 + knockback / 2, barY - 16, tw + 8, 13, 5, 5);
                g.setColor(new Color(255, 214, 96));
                g.drawString(tag, cx - tw / 2 + knockback / 2, barY - 6);
            }

            if (monster.isSlowed()) {
                g.setColor(new Color(120, 220, 255, 65));
                g.fillOval(cx - shadowW / 2 - 4 + knockback / 2, feet - 14, shadowW + 8, 18);
                g.setColor(new Color(175, 240, 255, 210));
                int spX = cx + knockback / 2 + (int) Math.round(Math.sin(animationTick * 0.25) * 14);
                int spY = topY + 10 + (animationTick % 12);
                g.drawLine(spX - 3, spY, spX + 3, spY);
                g.drawLine(spX, spY - 3, spX, spY + 3);
                g.fillRoundRect(barX, barY - 4, Math.max(4, (int) Math.round(barWidth * Math.min(1.0, monster.getSlowTicks() / 180.0))), 2, 2, 2);
            }
        } finally {
            g.dispose();
        }
    }

    private static double maxSpriteWidth(TrainingMonster monster, boolean hasAttackAnim, boolean hasMoveAnim) {
        if (monster.isMiniBoss()) {
            return hasAttackAnim ? 156.0 : hasMoveAnim ? 116.0 : 104.0;
        }
        if (monster.isGiant()) {
            return hasAttackAnim ? 135.0 : hasMoveAnim ? 100.0 : 90.0;
        }
        if (monster.isFast()) {
            return hasAttackAnim ? 102.0 : hasMoveAnim ? 80.0 : 60.0;
        }
        return hasAttackAnim ? 108.0 : hasMoveAnim ? 76.0 : 60.0;
    }

    private static double maxSpriteHeight(TrainingMonster monster, boolean hasAttackAnim, boolean hasMoveAnim) {
        if (monster.isMiniBoss()) {
            return hasAttackAnim ? 126.0 : hasMoveAnim ? 104.0 : 100.0;
        }
        if (monster.isGiant()) {
            return hasAttackAnim ? 110.0 : hasMoveAnim ? 90.0 : 86.0;
        }
        if (monster.isFast()) {
            return hasAttackAnim ? 72.0 : hasMoveAnim ? 60.0 : 58.0;
        }
        return hasAttackAnim ? 78.0 : hasMoveAnim ? 62.0 : 58.0;
    }

    private static BufferedImage[] createFlashSequence(BufferedImage[] frames) {
        BufferedImage[] flashes = new BufferedImage[frames.length];
        for (int i = 0; i < frames.length; i++) {
            flashes[i] = createFlashSprite(frames[i]);
        }
        return flashes;
    }

    private static BufferedImage createFlashSprite(BufferedImage src) {
        if (src == null) return null;
        BufferedImage flash = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                int argb = src.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;
                if (alpha > 32) {
                    flash.setRGB(x, y, (alpha << 24) | 0x00FFFFFF);
                }
            }
        }
        return flash;
    }

    private static void drawFallback(Graphics2D g, TrainingMonster monster, int animationTick, int offsetX, boolean flashing) {
        int x = monster.getX() + offsetX, y = monster.getY(), w = monster.getWidth(), h = monster.getHeight();
        int bob = monster.isAttacking() ? 0 : (animationTick / 12) % 2;
        int headY = y + 3 + bob;
        Color skin = flashing ? Color.WHITE
                : monster.isGiant() ? new Color(170, 100, 128)
                : monster.isFast() ? new Color(179, 145, 83) : new Color(105, 153, 102);
        g.setColor(new Color(44, 44, 58));
        g.fillRect(x + 7, y + h - 16, 9, 16);
        g.fillRect(x + w - 16, y + h - 16, 9, 16);
        g.setColor(skin.darker());
        g.fillRect(x + 1, headY + 5, w - 2, h / 2 - 1);
        g.setColor(skin);
        g.fillRect(x + 6, headY, w - 12, h / 2 + 4);
    }

    private static BufferedImage load(String resource) {
        try (InputStream stream = MonsterRenderer.class.getResourceAsStream(resource)) {
            return stream == null ? null : ImageIO.read(stream);
        } catch (IOException exception) {
            System.err.println("Cannot load " + resource + ": " + exception.getMessage());
            return null;
        }
    }

    private static BufferedImage[] trimSequence(BufferedImage... frames) {
        int validCount = 0;
        int commonW = -1;
        int commonH = -1;
        boolean sameDimensions = true;

        for (BufferedImage img : frames) {
            if (img != null) {
                validCount++;
                if (commonW == -1) {
                    commonW = img.getWidth();
                    commonH = img.getHeight();
                } else if (img.getWidth() != commonW || img.getHeight() != commonH) {
                    sameDimensions = false;
                }
            }
        }
        if (validCount == 0) return new BufferedImage[0];

        BufferedImage[] result = new BufferedImage[validCount];
        if (sameDimensions) {
            int left = commonW, top = commonH, right = -1, bottom = -1;
            for (BufferedImage img : frames) {
                if (img == null) continue;
                for (int y = 0; y < commonH; y++) {
                    for (int x = 0; x < commonW; x++) {
                        if ((img.getRGB(x, y) >>> 24) > 32) {
                            left = Math.min(left, x);
                            right = Math.max(right, x);
                            top = Math.min(top, y);
                            bottom = Math.max(bottom, y);
                        }
                    }
                }
            }
            if (right >= left) {
                int idx = 0;
                for (BufferedImage img : frames) {
                    if (img != null) {
                        result[idx++] = img.getSubimage(left, top, right - left + 1, bottom - top + 1);
                    }
                }
                return result;
            }
        }

        int idx = 0;
        for (BufferedImage img : frames) {
            if (img != null) {
                result[idx++] = trim(img);
            }
        }
        return result;
    }

    private static BufferedImage trim(BufferedImage image) {
        if (image == null) {
            return null;
        }
        int left = image.getWidth(), top = image.getHeight(), right = -1, bottom = -1;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) > 32) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        return right < left ? null : image.getSubimage(left, top, right - left + 1, bottom - top + 1);
    }
}