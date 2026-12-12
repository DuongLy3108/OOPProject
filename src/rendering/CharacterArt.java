package rendering;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Pixel-art sprite matrices and portrait helpers for Demon Lord, Princess,
 * and campaign cutscene/dialogue illustrations.
 */
public final class CharacterArt {
    private static final Map<Character, Color> DEMON_PALETTE = Map.ofEntries(
        Map.entry('K', new Color(20, 14, 24)),      // Dark outline
        Map.entry('H', new Color(156, 36, 56)),     // Crimson horns
        Map.entry('h', new Color(216, 74, 88)),     // Horn highlight
        Map.entry('A', new Color(46, 36, 62)),      // Obsidian armor
        Map.entry('a', new Color(76, 58, 102)),     // Armor highlight
        Map.entry('C', new Color(108, 20, 48)),     // Crimson cape
        Map.entry('c', new Color(64, 14, 34)),      // Dark cape
        Map.entry('E', new Color(255, 68, 92)),     // Glowing eyes
        Map.entry('G', new Color(224, 174, 68)),    // Dark gold trim
        Map.entry('S', new Color(74, 46, 34)),      // Staff wood
        Map.entry('P', new Color(188, 72, 255)),    // Staff orb purple
        Map.entry('p', new Color(245, 190, 255))    // Staff orb core
    );

    private static final String[] DEMON_LORD_MAP = {
        "....KK............KK....",
        "...KhhK..........KhhK...",
        "...KHHK..KKKKKK..KHHK...",
        "..pPKHK.KAAAAAAK.KHK....",
        ".PppPKKKAAaAAaAAKKK.....",
        ".KPPKKKAAKKKKKKAAK......",
        "..KSK.KAKEKAAKEKAK......",
        "..KSK.KAAKAAAAKAAK......",
        "..KSKKGAAAKKKKAAAGK.....",
        "..KSKCCAAAAAAAAAAKCK....",
        ".KKSKCcAaAGGGGGAaACCK...",
        ".KAAKCcAaAAAGAAAaACCK...",
        "..KSKCcKAAAAAAAAKCCcK...",
        "..KSK.cKAAaAAaAAKcCcK...",
        "..KSK..KAAAGGGAAK.cK....",
        "..KSK..KAAK..KAAK.......",
        "..KSK..KAAK..KAAK.......",
        "..KSK..KGGK..KGGK.......",
        "..KKK.KKKKK..KKKKK......"
    };

    private static final Map<Character, Color> PRINCESS_PALETTE = Map.ofEntries(
        Map.entry('K', new Color(42, 28, 36)),      // Dark outline
        Map.entry('G', new Color(248, 206, 74)),    // Crown gold
        Map.entry('R', new Color(226, 78, 118)),    // Crown gem
        Map.entry('Y', new Color(246, 202, 92)),    // Blonde hair
        Map.entry('y', new Color(212, 160, 58)),    // Hair shadow
        Map.entry('F', new Color(255, 224, 196)),   // Face skin
        Map.entry('B', new Color(255, 168, 174)),   // Blush
        Map.entry('E', new Color(44, 62, 112)),     // Eyes
        Map.entry('W', new Color(248, 246, 255)),   // White gown
        Map.entry('w', new Color(214, 218, 236)),   // Gown shadow
        Map.entry('P', new Color(236, 136, 176))    // Pink/rose sash
    );

    private static final String[] PRINCESS_MAP = {
        ".....KKKKKKKK.....",
        "....KGGRGGRGGK....",
        "....KKKKKKKKKK....",
        "...KYYYYYYYYYYK...",
        "..KYYyFFFFFFyYYK..",
        "..KYyFEFFFFEFyYK..",
        "..KYyFBFFFFBFyYK..",
        "..KYYyFFFFFFyYYK..",
        "...KYYKWWWWKYYK...",
        "..KYYKWPPPPWKYYK..",
        "..KYKWWPPPPWWKYK..",
        "...KKWWwWWwWWKK...",
        "...KWWWwWWwWWWK...",
        "..KWWWWwWWwWWWWK..",
        "..KWWWWwWWwWWWWK..",
        "..KWWWWGGGGWWWWK..",
        "...KKKKKKKKKKKK..."
    };

    private static final BufferedImage DEMON_LORD_SPRITE = loadOrFallback(
            buildSprite(DEMON_LORD_MAP, DEMON_PALETTE), "/res/monsters/boss.png");
    private static final BufferedImage PRINCESS_SPRITE = loadOrFallback(
            buildSprite(PRINCESS_MAP, PRINCESS_PALETTE), "/res/heroes/princess.png", "/res/heroes/priness.png");

    private CharacterArt() { }

    public static BufferedImage getDemonLordSprite() { return DEMON_LORD_SPRITE; }
    public static BufferedImage getPrincessSprite() { return PRINCESS_SPRITE; }

    public static void drawDemonLord(Graphics2D g, int x, int y, int width, int height, boolean casting, int tick) {
        if (DEMON_LORD_SPRITE == null) return;
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            double scale = Math.min((double) width / DEMON_LORD_SPRITE.getWidth(),
                    (double) height / DEMON_LORD_SPRITE.getHeight());
            int w = Math.max(1, (int) Math.round(DEMON_LORD_SPRITE.getWidth() * scale));
            int h = Math.max(1, (int) Math.round(DEMON_LORD_SPRITE.getHeight() * scale));
            int drawX = x + (width - w) / 2;
            int drawY = y + height - h;
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            // Flip horizontally so the Boss faces LEFT toward approaching heroes
            g2.drawImage(DEMON_LORD_SPRITE, drawX + w, drawY, -w, h, null);
            if (casting) {
                int cx = drawX + w / 2;
                int cy = drawY + h / 2;
                int pulse = 18 + (tick / 3) % 8;
                g2.setColor(new Color(204, 72, 255, 90));
                g2.setStroke(new BasicStroke(2.4f));
                g2.drawOval(cx - pulse, cy - pulse, pulse * 2, pulse * 2);
                int orbX = drawX + (int) Math.round(w * 0.22);
                int orbY = drawY + (int) Math.round(h * 0.20);
                g2.setColor(new Color(236, 98, 255, 165));
                g2.fillOval(orbX - 8, orbY - 8, 16, 16);
                g2.setColor(new Color(255, 220, 255, 230));
                g2.fillOval(orbX - 4, orbY - 4, 8, 8);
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
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(PRINCESS_SPRITE, drawX, drawY, w, h, null);
        } finally {
            g2.dispose();
        }
    }

    /** Draws the Princess inside an iron dungeon cage (or freed outside an opened cage). */
    public static void drawPrincessCage(Graphics2D graphics, int cageX, int cageY, int cageW, int cageH,
                                        boolean freed, int tick) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            int bob = freed ? (int) Math.round(Math.sin(tick * 0.14) * 3) : (int) Math.round(Math.sin(tick * 0.08) * 1);

            // Soft glow behind princess
            g.setColor(freed ? new Color(255, 226, 118, 95) : new Color(180, 145, 220, 45));
            g.fillOval(cageX - 4, cageY + 6, cageW + 8, cageH - 4);

            // Cage back frame
            g.setColor(new Color(26, 20, 30, 180));
            g.fillRoundRect(cageX + 2, cageY + 8, cageW - 4, cageH - 10, 8, 8);

            // Princess sprite inside (or slightly stepped forward when freed)
            int pW = 46;
            int pH = 52;
            int px = cageX + (cageW - pW) / 2 - (freed ? 12 : 0);
            int py = cageY + cageH - pH - 4 + bob;
            drawPrincess(g, px, py, pW, pH);

            if (!freed) {
                // Iron cage bars
                g.setColor(new Color(92, 98, 114));
                g.setStroke(new BasicStroke(2.2f));
                g.drawRoundRect(cageX + 2, cageY + 8, cageW - 4, cageH - 10, 8, 8);
                for (int barX = cageX + 10; barX < cageX + cageW - 6; barX += 10) {
                    g.drawLine(barX, cageY + 8, barX, cageY + cageH - 2);
                }
                g.setColor(new Color(140, 146, 165));
                g.drawLine(cageX + 2, cageY + 24, cageX + cageW - 2, cageY + 24);
                // Padlock
                g.setColor(new Color(224, 178, 62));
                g.fillRoundRect(cageX + 4, cageY + cageH / 2 - 2, 8, 10, 3, 3);
            } else {
                // Broken open cage rim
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

    /** Draws speaker portrait inside dialogue UI boxes. */
    public static void drawSpeakerPortrait(Graphics2D g, String speakerKey, int x, int y, int size) {
        switch (speakerKey) {
            case "LEAD" -> HeroRenderer.drawTierIcon(g, 1, x, y, size);
            case "WARRIOR" -> HeroRenderer.drawCardPortrait(g, "WARRIOR", x, y, size);
            case "ARCHER" -> HeroRenderer.drawCardPortrait(g, "ARCHER", x, y, size);
            case "MAGE" -> HeroRenderer.drawCardPortrait(g, "MAGE", x, y, size);
            case "BOSS" -> drawDemonLord(g, x, y, size, size, false, 0);
            case "PRINCESS" -> drawPrincess(g, x + 2, y + 2, size - 4, size - 4);
            default -> HeroRenderer.drawTierIcon(g, 1, x, y, size);
        }
    }

    private static BufferedImage loadOrFallback(BufferedImage fallback, String... resources) {
        for (String res : resources) {
            try (InputStream stream = CharacterArt.class.getResourceAsStream(res)) {
                if (stream != null) {
                    BufferedImage loaded = trim(ImageIO.read(stream));
                    if (loaded != null) return loaded;
                }
            } catch (IOException exception) {
                System.err.println("Cannot load " + res + ": " + exception.getMessage());
            }
        }
        return fallback;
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

    private static BufferedImage buildSprite(String[] rows, Map<Character, Color> palette) {
        int h = rows.length;
        int w = rows[0].length();
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            String row = rows[y];
            for (int x = 0; x < w; x++) {
                char ch = x < row.length() ? row.charAt(x) : '.';
                Color c = palette.get(ch);
                if (c != null) {
                    img.setRGB(x, y, c.getRGB());
                }
            }
        }
        return img;
    }
}
