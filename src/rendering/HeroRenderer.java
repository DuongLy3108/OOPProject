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
import javax.imageio.ImageIO;

/** Cached classpath sprites; gameplay bounds are independent of the art. */
public final class HeroRenderer {
    private static final BufferedImage[] KNIGHTS = loadTiers();
    private static final BufferedImage ARCHER = trim(load("/res/heroes/archer.png"));
    private static final BufferedImage MAGE = trim(load("/res/heroes/mage.png"));
    private static final Color GOLD = new Color(246, 204, 115);
    private static final Color HEALTH = new Color(100, 214, 166);
    private HeroRenderer() { }

    public static void draw(Graphics graphics, Hero hero) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            boolean leader = hero instanceof LeadKnight;
            int cx = hero.getX() + hero.getWidth() / 2;
            int feet = hero.getY() + hero.getHeight();
            g.setColor(new Color(0, 0, 0, 70));
            g.fillOval(cx - 24, feet - 7, 48, 12);
            if (leader) {
                g.setColor(new Color(246, 204, 115, 180));
                g.setStroke(new BasicStroke(1.6f));
                g.drawOval(cx - 26, feet - 10, 52, 16);
            }
            HeroState state = hero.getState();
            int bob = state == HeroState.MOVING
                    ? (int) Math.round(Math.sin(hero.getAnimationTick() * .45) * 2) : 0;
            int lunge = state == HeroState.ATTACKING ? (hero.isFacingRight() ? 4 : -4) : 0;
            BufferedImage sprite = hero instanceof Archer ? ARCHER
                    : hero instanceof Mage ? MAGE
                    : KNIGHTS[hero.getLevel() - 1];
            if (sprite != null) {
                double scale = Math.min(70.0 / sprite.getWidth(), (leader ? 70.0 : 61.0) / sprite.getHeight());
                int w = Math.max(1, (int) Math.round(sprite.getWidth() * scale));
                int h = Math.max(1, (int) Math.round(sprite.getHeight() * scale));
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g.drawImage(sprite, hero.isFacingRight() ? cx - w / 2 + lunge : cx + w / 2 + lunge,
                        feet - h + bob, hero.isFacingRight() ? w : -w, h, null);
            } else drawFallback(g, cx + lunge, feet + bob, hero.getLevel());
            if (hero instanceof Warrior) {
                int shieldX = hero.isFacingRight() ? cx + 6 + lunge : cx - 18 + lunge;
                int shieldY = feet - 28 + bob;
                g.setColor(new Color(88, 128, 178));
                g.fillRoundRect(shieldX, shieldY, 12, 16, 4, 4);
                g.setColor(GOLD);
                g.setStroke(new BasicStroke(1.6f));
                g.drawRoundRect(shieldX, shieldY, 12, 16, 4, 4);
                g.drawLine(shieldX + 6, shieldY + 3, shieldX + 6, shieldY + 13);
            }
            if (state == HeroState.ATTACKING && !(hero instanceof Archer) && !(hero instanceof Mage)) {
                g.setColor(new Color(250, 228, 161, 190));
                g.setStroke(new BasicStroke(3));
                g.drawArc(hero.isFacingRight() ? cx + 10 : cx - 54, feet - 54,
                        44, 46, hero.isFacingRight() ? -70 : 110, 140);
            } else if (state == HeroState.ATTACKING && hero instanceof Mage) {
                int orbX = hero.isFacingRight() ? cx + 20 : cx - 28;
                int orbY = feet - 38;
                g.setColor(new Color(172, 118, 255, 165));
                g.fillOval(orbX - 5, orbY - 5, 18, 18);
                g.setColor(new Color(130, 235, 255, 220));
                g.fillOval(orbX, orbY, 8, 8);
            }
            if (state == HeroState.HURT) {
                g.setColor(new Color(255, 119, 119, 200));
                g.setStroke(new BasicStroke(2));
                g.drawRoundRect(hero.getX() - 2, hero.getY() - 3,
                        hero.getWidth() + 4, hero.getHeight() + 5, 8, 8);
            }
            int barY = hero.getY() - (leader ? 25 : 17);
            g.setColor(new Color(10, 18, 23, 220));
            g.fillRoundRect(cx - 21, barY - 1, 42, 6, 4, 4);
            g.setColor(HEALTH);
            g.fillRoundRect(cx - 20, barY, (int) Math.round(40.0 * hero.getHp() / hero.getMaxHp()), 4, 3, 3);
            if (leader) {
                g.setFont(new Font("Segoe UI", Font.BOLD, 9));
                String label = "KNIGHT " + hero.getLevel();
                g.setColor(GOLD);
                g.drawString(label, cx - g.getFontMetrics().stringWidth(label) / 2, barY - 5);
            }
        } finally { g.dispose(); }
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

    private static void drawFallback(Graphics2D g, int cx, int feet, int tier) {
        g.setColor(new Color(32, 43, 62)); g.fillRect(cx - 16, feet - 49, 32, 44);
        g.setColor(new Color(117, 168, 191));
        g.fillRect(cx - 12, feet - 48, 24, 19); g.fillRect(cx - 15, feet - 27, 30, 18);
        g.setColor(tier == 1 ? HEALTH : tier == 2 ? new Color(219, 84, 74) : GOLD);
        g.fillRect(cx - 15, feet - 30, 30, 5);
        g.setColor(GOLD); g.fillRect(cx - 13, feet - 39, 26, 3);
        g.setColor(new Color(200, 229, 241)); g.fillRect(cx + 18, feet - 41, 4, 29);
    }

    private static BufferedImage[] loadTiers() {
        BufferedImage[] result = new BufferedImage[3];
        BufferedImage atlas = load("/res/heroes/knight-tiers.png");
        if (atlas != null) for (int i = 0; i < 3; i++) {
            int left = i * atlas.getWidth() / 3, right = (i + 1) * atlas.getWidth() / 3;
            result[i] = trim(atlas.getSubimage(left, 0, right - left, atlas.getHeight()));
        }
        return result;
    }

    private static BufferedImage loadFirst(String... resources) {
        for (String r : resources) {
            BufferedImage img = load(r);
            if (img != null) return img;
        }
        return null;
    }

    private static BufferedImage load(String resource) {
        try (InputStream stream = HeroRenderer.class.getResourceAsStream(resource)) {
            return stream == null ? null : ImageIO.read(stream);
        } catch (IOException exception) {
            System.err.println("Cannot load " + resource + ": " + exception.getMessage());
            return null;
        }
    }

    private static BufferedImage trim(BufferedImage image) {
        if (image == null) return null;
        int left = image.getWidth(), top = image.getHeight(), right = -1, bottom = -1;
        for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) {
            if ((image.getRGB(x, y) >>> 24) > 32) {
                left = Math.min(left, x); right = Math.max(right, x);
                top = Math.min(top, y); bottom = Math.max(bottom, y);
            }
        }
        return right < left ? null : image.getSubimage(left, top, right - left + 1, bottom - top + 1);
    }
}
