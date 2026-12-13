package rendering;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;

public final class CharacterArt {
    private static final BufferedImage DEMON_LORD_SPRITE = load("/res/monsters/boss.png");
    private static final BufferedImage PRINCESS_SPRITE = load("/res/heroes/princess.png");

    private CharacterArt() { }

    public static BufferedImage getDemonLordSprite() { return DEMON_LORD_SPRITE; }
    public static BufferedImage getPrincessSprite() { return PRINCESS_SPRITE; }

    public static void drawDemonLord(Graphics2D g, int x, int y, int width, int height, boolean casting, int tick) {
        int boostedW = (int) Math.round(width * 1.48);
        int boostedH = (int) Math.round(height * 1.48);
        int boostedX = x + (width - boostedW) / 2;
        int boostedY = y + height - boostedH;
        drawDemonLordSprite(g, boostedX, boostedY, boostedW, boostedH, casting, tick);
    }

    private static void drawDemonLordSprite(Graphics2D g, int x, int y, int width, int height, boolean casting, int tick) {
        if (DEMON_LORD_SPRITE == null) return;
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            double scale = Math.min((double) width / DEMON_LORD_SPRITE.getWidth(),
                    (double) height / DEMON_LORD_SPRITE.getHeight());
            int w = Math.max(1, (int) Math.round(DEMON_LORD_SPRITE.getWidth() * scale));
            int h = Math.max(1, (int) Math.round(DEMON_LORD_SPRITE.getHeight() * scale));
            int drawX = x + (width - w) / 2;
            int drawY = y + height - h;
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g2.drawImage(DEMON_LORD_SPRITE, drawX, drawY, w, h, null);
            if (casting) {
                int cx = drawX + w / 2;
                int cy = drawY + h / 2;
                int pulse = 24 + (tick / 3) % 10;
                g2.setColor(new Color(204, 72, 255, 90));
                g2.setStroke(new BasicStroke(2.4f));
                g2.drawOval(cx - pulse, cy - pulse, pulse * 2, pulse * 2);
                int orbX = drawX + (int) Math.round(w * 0.72);
                int orbY = drawY + (int) Math.round(h * 0.24);
                g2.setColor(new Color(236, 98, 255, 165));
                g2.fillOval(orbX - 10, orbY - 10, 20, 20);
                g2.setColor(new Color(255, 220, 255, 230));
                g2.fillOval(orbX - 5, orbY - 5, 10, 10);
            }
        } finally {
            g2.dispose();
        }
    }

    public static void drawPrincess(Graphics2D g, int x, int y, int width, int height) {
        if (PRINCESS_SPRITE == null) return;
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            double scale = Math.min((double) width / PRINCESS_SPRITE.getWidth(),
                    (double) height / PRINCESS_SPRITE.getHeight());
            int w = Math.max(1, (int) Math.round(PRINCESS_SPRITE.getWidth() * scale));
            int h = Math.max(1, (int) Math.round(PRINCESS_SPRITE.getHeight() * scale));
            int drawX = x + (width - w) / 2;
            int drawY = y + height - h;
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g2.drawImage(PRINCESS_SPRITE, drawX, drawY, w, h, null);
        } finally {
            g2.dispose();
        }
    }

    public static void drawPrincessCage(Graphics2D graphics, int cageX, int cageY, int cageW, int cageH,
                                        boolean freed, int tick) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            int bob = freed ? (int) Math.round(Math.sin(tick * 0.14) * 3) : (int) Math.round(Math.sin(tick * 0.08) * 1);

            g.setColor(freed ? new Color(255, 226, 118, 95) : new Color(180, 145, 220, 45));
            g.fillOval(cageX - 4, cageY + 6, cageW + 8, cageH - 4);

            g.setColor(new Color(26, 20, 30, 180));
            g.fillRoundRect(cageX + 2, cageY + 8, cageW - 4, cageH - 10, 8, 8);

            int pW = 46;
            int pH = 52;
            int px = cageX + (cageW - pW) / 2 - (freed ? 12 : 0);
            int py = cageY + cageH - pH - 4 + bob;
            drawPrincess(g, px, py, pW, pH);

            if (!freed) {
                g.setColor(new Color(92, 98, 114));
                g.setStroke(new BasicStroke(2.2f));
                g.drawRoundRect(cageX + 2, cageY + 8, cageW - 4, cageH - 10, 8, 8);
                for (int barX = cageX + 10; barX < cageX + cageW - 6; barX += 10) {
                    g.drawLine(barX, cageY + 8, barX, cageY + cageH - 2);
                }
                g.setColor(new Color(140, 146, 165));
                g.drawLine(cageX + 2, cageY + 24, cageX + cageW - 2, cageY + 24);
                g.setColor(new Color(224, 178, 62));
                g.fillRoundRect(cageX + 4, cageY + cageH / 2 - 2, 8, 10, 3, 3);
            } else {
                g.setColor(new Color(92, 98, 114, 140));
                g.setStroke(new BasicStroke(2f));
                g.drawLine(cageX + cageW - 2, cageY + 8, cageX + cageW - 2, cageY + cageH - 2);
                g.drawLine(cageX + 8, cageY + 8, cageX + cageW - 2, cageY + 8);
                g.setColor(new Color(255, 224, 102));
                g.fillOval(px + pW / 2 - 4, py - 12, 8, 8);
            }
        } finally {
            g.dispose();
        }
    }

    public static void drawSpeakerPortrait(Graphics2D g, String speakerKey, int x, int y, int size) {
        switch (speakerKey) {
            case "LEAD" -> HeroRenderer.drawTierIcon(g, 1, x, y, size);
            case "WARRIOR" -> HeroRenderer.drawCardPortrait(g, "WARRIOR", x, y, size);
            case "ARCHER" -> HeroRenderer.drawCardPortrait(g, "ARCHER", x, y, size);
            case "MAGE" -> HeroRenderer.drawCardPortrait(g, "MAGE", x, y, size);
            case "BOSS" -> drawDemonLordSprite(g, x, y, size, size, false, 0);
            case "PRINCESS" -> drawPrincess(g, x + 2, y + 2, size - 4, size - 4);
            default -> HeroRenderer.drawTierIcon(g, 1, x, y, size);
        }
    }

    private static BufferedImage load(String resource) {
        try (InputStream stream = CharacterArt.class.getResourceAsStream(resource)) {
            if (stream != null) {
                return trim(ImageIO.read(stream));
            }
        } catch (IOException exception) {
            System.err.println("Cannot load " + resource + ": " + exception.getMessage());
        }
        return null;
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