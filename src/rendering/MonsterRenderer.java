package rendering;

import entities.monsters.TrainingMonster;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;

/** Cached classpath sprites for monster variants; hitboxes remain independent of art. */
public final class MonsterRenderer {
    private static final BufferedImage[] SPRITES = loadSprites();

    private MonsterRenderer() { }

    public static void draw(Graphics graphics, TrainingMonster monster, int animationTick) {
        if (monster == null || monster.isDead()) { return; }
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            int variant = monster.isGiant() ? 2 : monster.isFast() ? 1 : 0;
            BufferedImage sprite = SPRITES[variant];
            int cx = monster.getX() + monster.getWidth() / 2;
            int feet = monster.getY() + monster.getHeight();
            int bob = monster.isAttacking() ? 0 : (int) Math.round(Math.sin(animationTick * 0.42) * 2);
            int lunge = monster.isAttacking() ? ((animationTick / 6) % 2 == 0 ? -4 : -1) : 0;

            g.setColor(new Color(15, 22, 26, 95));
            int shadowW = monster.isGiant() ? 56 : 42;
            g.fillOval(cx - shadowW / 2, feet - 6, shadowW, 11);

            int topY;
            if (sprite != null) {
                double maxW = monster.isGiant() ? 76.0 : 62.0;
                double maxH = monster.isGiant() ? 74.0 : 58.0;
                double scale = Math.min(maxW / sprite.getWidth(), maxH / sprite.getHeight());
                int w = Math.max(1, (int) Math.round(sprite.getWidth() * scale));
                int h = Math.max(1, (int) Math.round(sprite.getHeight() * scale));
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.drawImage(sprite, cx - w / 2 + lunge, feet - h + bob, w, h, null);
                topY = feet - h + bob;
            } else {
                drawFallback(g, monster, animationTick);
                topY = monster.getY();
            }

            // Health bar cleanly above sprite head
            int barWidth = monster.isMiniBoss() ? 64 : monster.isGiant() ? 52 : 38;
            int barX = cx - barWidth / 2;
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
                g.fillRoundRect(cx - tw / 2 - 4, barY - 16, tw + 8, 13, 5, 5);
                g.setColor(new Color(255, 214, 96));
                g.drawString(tag, cx - tw / 2, barY - 6);
            }

            // Frost slow aura when chilled by Mage's MagicBall
            if (monster.isSlowed()) {
                g.setColor(new Color(120, 220, 255, 65));
                g.fillOval(cx - shadowW / 2 - 4, feet - 14, shadowW + 8, 18);
                g.setColor(new Color(175, 240, 255, 210));
                int spX = cx + (int) Math.round(Math.sin(animationTick * 0.25) * 14);
                int spY = topY + 10 + (animationTick % 12);
                g.drawLine(spX - 3, spY, spX + 3, spY);
                g.drawLine(spX, spY - 3, spX, spY + 3);
                // Small blue frost indicator bar above HP bar
                g.fillRoundRect(barX, barY - 4, Math.max(4, (int) Math.round(barWidth * Math.min(1.0, monster.getSlowTicks() / 180.0))), 2, 2, 2);
            }
        } finally {
            g.dispose();
        }
    }

    private static void drawFallback(Graphics2D g, TrainingMonster monster, int animationTick) {
        int x = monster.getX(), y = monster.getY(), w = monster.getWidth(), h = monster.getHeight();
        int bob = monster.isAttacking() ? 0 : (animationTick / 12) % 2;
        int headY = y + 3 + bob;
        Color skin = monster.isGiant() ? new Color(170, 100, 128)
                : monster.isFast() ? new Color(179, 145, 83) : new Color(105, 153, 102);
        g.setColor(new Color(44, 44, 58));
        g.fillRect(x + 7, y + h - 16, 9, 16);
        g.fillRect(x + w - 16, y + h - 16, 9, 16);
        g.setColor(skin.darker());
        g.fillRect(x + 1, headY + 5, w - 2, h / 2 - 1);
        g.setColor(skin);
        g.fillRect(x + 6, headY, w - 12, h / 2 + 4);
    }

    private static BufferedImage[] loadSprites() {
        BufferedImage[] result = new BufferedImage[3];
        BufferedImage atlas = load("/res/monsters/monsters.png");
        if (atlas != null) {
            for (int i = 0; i < 3; i++) {
                int left = i * atlas.getWidth() / 3;
                int right = (i + 1) * atlas.getWidth() / 3;
                result[i] = trim(atlas.getSubimage(left, 0, right - left, atlas.getHeight()));
            }
        }
        return result;
    }

    private static BufferedImage load(String resource) {
        try (InputStream stream = MonsterRenderer.class.getResourceAsStream(resource)) {
            return stream == null ? null : ImageIO.read(stream);
        } catch (IOException exception) {
            System.err.println("Cannot load " + resource + ": " + exception.getMessage());
            return null;
        }
    }

    private static BufferedImage trim(BufferedImage image) {
        if (image == null) { return null; }
        int left = image.getWidth(), top = image.getHeight(), right = -1, bottom = -1;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) > 32) {
                    left = Math.min(left, x); right = Math.max(right, x);
                    top = Math.min(top, y); bottom = Math.max(bottom, y);
                }
            }
        }
        return right < left ? null : image.getSubimage(left, top, right - left + 1, bottom - top + 1);
    }
}
