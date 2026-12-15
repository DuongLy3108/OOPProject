package rendering;

import base.Hero;
import entities.heroes.Archer;
import entities.heroes.HeroState;
import entities.heroes.LeadKnight;
import entities.heroes.Mage;
import entities.heroes.Warrior;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.WeakHashMap;
import javax.imageio.ImageIO;

public final class HeroRenderer {
    private static final int ATTACK_FRAME_TICKS = 4;
    private static final int HIT_DURATION = 9;

    private static final BufferedImage[] KNIGHTS = {
            trim(load("/res/heroes/knight-tier1.png")),
            trim(load("/res/heroes/knight-tier2.png")),
            trim(load("/res/heroes/knight-tier3.png"))
    };
    private static final BufferedImage[][] KNIGHT_ATTACKS = {
            loadAttackSequence("/res/heroes/knight-tier-1"),
            loadAttackSequence("/res/heroes/knight-tier-2"),
            loadAttackSequence("/res/heroes/knight-tier-3")
    };

    private static final BufferedImage WARRIOR = trim(load("/res/heroes/pawn.png"));
    private static final BufferedImage[] WARRIOR_ATTACK = loadAttackSequence("/res/heroes/pawn");

    private static final BufferedImage ARCHER = trim(load("/res/heroes/archer.png"));
    private static final BufferedImage[] ARCHER_ATTACK = loadAttackSequence("/res/heroes/archer");

    private static final BufferedImage MAGE = trim(load("/res/heroes/mage.png"));
    private static final BufferedImage[] MAGE_ATTACK = loadAttackSequence("/res/heroes/mage");

    private static final Color GOLD = new Color(246, 204, 115);
    private static final Color HEALTH = new Color(100, 214, 166);

    private static final Map<Hero, HitState> HIT_STATES = new WeakHashMap<>();
    private static final Map<BufferedImage, BufferedImage> FLASH_CACHE = new IdentityHashMap<>();

    private static final class HitState {
        int lastHp;
        int hitTicks;
        int lastTick;
        boolean wasHurt;

        HitState(int initialHp, int initialTick, boolean hurt) {
            this.lastHp = initialHp;
            this.hitTicks = hurt ? HIT_DURATION : 0;
            this.lastTick = initialTick;
            this.wasHurt = hurt;
        }
    }

    private HeroRenderer() { }

    public static void draw(Graphics graphics, Hero hero) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            boolean leader = hero instanceof LeadKnight;
            HeroState state = hero.getState();
            int animTick = hero.getAnimationTick();
            boolean isHurt = state == HeroState.HURT;

            HitState hitState = HIT_STATES.computeIfAbsent(
                    hero, h -> new HitState(h.getHp(), animTick, isHurt));
            if (hero.getHp() < hitState.lastHp || (isHurt && !hitState.wasHurt)) {
                hitState.hitTicks = HIT_DURATION;
            }
            hitState.lastHp = hero.getHp();
            hitState.wasHurt = isHurt;
            if (hitState.hitTicks > 0 && animTick != hitState.lastTick) {
                hitState.hitTicks--;
            }
            hitState.lastTick = animTick;

            double hitProgress = (double) hitState.hitTicks / HIT_DURATION;
            int dirSign = hero.isFacingRight() ? -1 : 1; // Bị đánh từ phía trước -> giật lùi về sau
            int knockback = hitState.hitTicks > 0
                    ? dirSign * (int) Math.round(hitProgress * (leader ? 7.0 : 9.0)) : 0;
            int shake = hitState.hitTicks > 0
                    ? (hitState.hitTicks % 2 == 0 ? 1 : -1) * (int) Math.ceil(hitProgress * 3.0) : 0;
            int hitOffsetX = knockback + shake;

            int cx = hero.getX() + hero.getWidth() / 2;
            int feet = hero.getY() + hero.getHeight();

            g.setColor(new Color(0, 0, 0, 70));
            g.fillOval(cx - 24 + knockback / 2, feet - 7, 48, 12);
            if (leader) {
                g.setColor(new Color(246, 204, 115, 180));
                g.setStroke(new BasicStroke(1.6f));
                g.drawOval(cx - 26 + knockback / 2, feet - 10, 52, 16);
            }

            BufferedImage[] attackFrames = state == HeroState.ATTACKING ? attackFramesFor(hero) : null;
            boolean useAttackAnim = attackFrames != null && attackFrames.length > 0;

            int bob = state == HeroState.MOVING
                    ? (int) Math.round(Math.sin(animTick * .45) * 2) : 0;
            int lunge = (state == HeroState.ATTACKING && !useAttackAnim)
                    ? (hero.isFacingRight() ? 4 : -4) : 0;

            BufferedImage sprite = useAttackAnim
                    ? attackFrames[(animTick / ATTACK_FRAME_TICKS) % attackFrames.length]
                    : idleSpriteFor(hero);

            if (sprite != null) {
                double maxW = useAttackAnim ? 102.0 : 70.0;
                double maxH = leader ? 70.0 : 61.0;
                double scale = Math.min(maxW / sprite.getWidth(), maxH / sprite.getHeight());
                int w = Math.max(1, (int) Math.round(sprite.getWidth() * scale));
                int h = Math.max(1, (int) Math.round(sprite.getHeight() * scale));
                int forwardOffset = useAttackAnim ? (hero.isFacingRight() ? 6 : -6) : 0;
                int drawX = (hero.isFacingRight() ? cx - w / 2 : cx + w / 2) + lunge + forwardOffset + hitOffsetX;
                int drawY = feet - h + bob;

                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g.drawImage(sprite, drawX, drawY, hero.isFacingRight() ? w : -w, h, null);

                // 1. Hit Flash: nháy sáng trắng pha đỏ nhạt theo đúng silhouette pixel của tướng
                if (hitState.hitTicks > 0) {
                    BufferedImage flash = getFlashSprite(sprite);
                    if (flash != null) {
                        Composite before = g.getComposite();
                        float flashAlpha = Math.min(0.88f, (float) hitProgress * 0.92f);
                        g.setComposite(AlphaComposite.SrcOver.derive(flashAlpha));
                        g.drawImage(flash, drawX, drawY, hero.isFacingRight() ? w : -w, h, null);
                        g.setComposite(before);
                    }
                }
            } else {
                drawFallback(g, cx + lunge + hitOffsetX, feet + bob, hero.getLevel(), hitState.hitTicks > 0);
            }

            // 2. Tia sáng & vòng xung kích lúc vừa trúng đòn
            if (hitState.hitTicks > 0) {
                drawImpactSpark(g, cx + hitOffsetX, feet - 30, hero.isFacingRight(), hitProgress);
            }

            if (state == HeroState.ATTACKING && !useAttackAnim) {
                if (!(hero instanceof Archer) && !(hero instanceof Mage)) {
                    g.setColor(new Color(250, 228, 161, 190));
                    g.setStroke(new BasicStroke(3));
                    g.drawArc(hero.isFacingRight() ? cx + 10 : cx - 54, feet - 54,
                            44, 46, hero.isFacingRight() ? -70 : 110, 140);
                } else if (hero instanceof Mage) {
                    int orbX = hero.isFacingRight() ? cx + 20 : cx - 28;
                    int orbY = feet - 38;
                    g.setColor(new Color(172, 118, 255, 165));
                    g.fillOval(orbX - 5, orbY - 5, 18, 18);
                    g.setColor(new Color(130, 235, 255, 220));
                    g.fillOval(orbX, orbY, 8, 8);
                }
            }

            int barX = cx - 21 + knockback / 2;
            int barY = hero.getY() - (leader ? 25 : 17);
            g.setColor(new Color(10, 18, 23, 220));
            g.fillRoundRect(barX, barY - 1, 42, 6, 4, 4);
            g.setColor(hitState.hitTicks > 0 ? new Color(255, 132, 112) : HEALTH);
            g.fillRoundRect(barX + 1, barY, (int) Math.round(40.0 * hero.getHp() / hero.getMaxHp()), 4, 3, 3);
            if (leader) {
                g.setFont(new Font("Segoe UI", Font.BOLD, 9));
                String label = "KNIGHT " + hero.getLevel();
                g.setColor(GOLD);
                g.drawString(label, cx + knockback / 2 - g.getFontMetrics().stringWidth(label) / 2, barY - 5);
            }
        } finally {
            g.dispose();
        }
    }

    private static void drawImpactSpark(Graphics2D g, int cx, int cy, boolean facingRight, double hitProgress) {
        Composite before = g.getComposite();
        try {
            float alpha = (float) Math.max(0.0, Math.min(1.0, hitProgress));
            g.setComposite(AlphaComposite.SrcOver.derive(alpha));

            int impactX = cx + (facingRight ? 12 : -12);
            int ringR = (int) Math.round(10 + (1.0 - hitProgress) * 18);

            // Vòng xung kích cam-đỏ bung ra tại điểm va chạm
            g.setColor(new Color(255, 110, 82, 170));
            g.setStroke(new BasicStroke(2.2f));
            g.drawOval(impactX - ringR, cy - ringR, ringR * 2, ringR * 2);

            // Tia lóe chéo màu trắng-vàng ở những nhịp đầu
            if (hitProgress > 0.45) {
                int len = (int) Math.round(11 * hitProgress);
                g.setColor(new Color(255, 245, 200));
                g.setStroke(new BasicStroke(2.0f));
                g.drawLine(impactX - len, cy - len, impactX + len, cy + len);
                g.drawLine(impactX - len, cy + len, impactX + len, cy - len);
            }
        } finally {
            g.setComposite(before);
        }
    }

    private static BufferedImage getFlashSprite(BufferedImage src) {
        if (src == null) return null;
        return FLASH_CACHE.computeIfAbsent(src, HeroRenderer::createFlashSprite);
    }

    private static BufferedImage createFlashSprite(BufferedImage src) {
        BufferedImage flash = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                int argb = src.getRGB(x, y);
                int alpha = (argb >>> 24) & 0xFF;
                if (alpha > 32) {
                    // Ánh sáng trắng pha sắc đỏ ấm để phân biệt rõ hiệu ứng tướng trúng đòn
                    flash.setRGB(x, y, (alpha << 24) | 0x00FFD8D8);
                }
            }
        }
        return flash;
    }

    private static BufferedImage idleSpriteFor(Hero hero) {
        if (hero instanceof Warrior) return WARRIOR;
        if (hero instanceof Archer) return ARCHER;
        if (hero instanceof Mage) return MAGE;
        int tierIndex = Math.max(0, Math.min(KNIGHTS.length - 1, hero.getLevel() - 1));
        return KNIGHTS[tierIndex];
    }

    private static BufferedImage[] attackFramesFor(Hero hero) {
        if (hero instanceof Warrior) return WARRIOR_ATTACK;
        if (hero instanceof Archer) return ARCHER_ATTACK;
        if (hero instanceof Mage) return MAGE_ATTACK;
        int tierIndex = Math.max(0, Math.min(KNIGHT_ATTACKS.length - 1, hero.getLevel() - 1));
        return KNIGHT_ATTACKS[tierIndex];
    }

    public static void drawTierIcon(Graphics2D graphics, int tier, int x, int y, int size) {
        BufferedImage sprite = KNIGHTS[Math.max(0, Math.min(2, tier - 1))];
        drawScaledSprite(graphics, sprite, x, y, size);
    }

    public static void drawCardPortrait(Graphics2D graphics, String type, int x, int y, int size) {
        BufferedImage sprite = spriteForType(type);
        drawScaledSprite(graphics, sprite, x, y, size);
    }

    public static void drawPlacementGhost(Graphics2D graphics, String type, int x, int y, int size, float alpha) {
        BufferedImage sprite = spriteForType(type);
        if (sprite == null) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            Composite before = g.getComposite();
            g.setComposite(AlphaComposite.SrcOver.derive(alpha));
            drawScaledSprite(g, sprite, x, y, size);
            g.setComposite(before);
        } finally {
            g.dispose();
        }
    }

    private static BufferedImage spriteForType(String type) {
        if ("WARRIOR".equalsIgnoreCase(type) || "PAWN".equalsIgnoreCase(type)) return WARRIOR;
        if ("ARCHER".equalsIgnoreCase(type)) return ARCHER;
        if ("MAGE".equalsIgnoreCase(type)) return MAGE;
        return KNIGHTS[0];
    }

    private static void drawScaledSprite(Graphics2D graphics, BufferedImage sprite, int x, int y, int size) {
        if (sprite == null) return;
        double scale = Math.min((double) size / sprite.getWidth(), (double) size / sprite.getHeight());
        int w = Math.max(1, (int) Math.round(sprite.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(sprite.getHeight() * scale));
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(sprite, x + (size - w) / 2, y + size - h, w, h, null);
        } finally {
            g.dispose();
        }
    }

    private static void drawFallback(Graphics2D g, int cx, int feet, int tier, boolean flashing) {
        g.setColor(flashing ? Color.WHITE : new Color(32, 43, 62));
        g.fillRect(cx - 16, feet - 49, 32, 44);
        g.setColor(flashing ? new Color(255, 210, 210) : new Color(117, 168, 191));
        g.fillRect(cx - 12, feet - 48, 24, 19);
        g.fillRect(cx - 15, feet - 27, 30, 18);
        g.setColor(tier == 1 ? HEALTH : tier == 2 ? new Color(219, 84, 74) : GOLD);
        g.fillRect(cx - 15, feet - 30, 30, 5);
        g.setColor(GOLD);
        g.fillRect(cx - 13, feet - 39, 26, 3);
        g.setColor(new Color(200, 229, 241));
        g.fillRect(cx + 18, feet - 41, 4, 29);
    }

    private static BufferedImage[] loadAttackSequence(String folder) {
        return trimSequence(
                load(folder + "/attack-1.png"),
                load(folder + "/attack-2.png"),
                load(folder + "/attack-3.png"),
                load(folder + "/attack-4.png"),
                load(folder + "/attack-5.png")
        );
    }

    private static BufferedImage load(String resource) {
        try (InputStream stream = HeroRenderer.class.getResourceAsStream(resource)) {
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
        if (image == null) return null;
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