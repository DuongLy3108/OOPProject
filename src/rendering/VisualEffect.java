package rendering;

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

/** Lightweight transient visual effect (frost splash rings, boss summon sigils, floating text, animated coins). */
public class VisualEffect {
    public enum Kind { FROST_BURST, SUMMON_SIGIL, GOLD_TEXT, KEY_BURST }

    private static final int COIN_FRAME_TICKS = 5;
    private static final BufferedImage[] COIN_FRAMES = loadSequence(
            "/res/ui/coin/coin-1.png",
            "/res/ui/coin/coin-2.png",
            "/res/ui/coin/coin-3.png",
            "/res/ui/coin/coin-4.png",
            "/res/ui/coin/coin-5.png",
            "/res/ui/coin/coin-6.png",
            "/res/ui/coin/coin-7.png"
    );

    private final Kind kind;
    private final int x;
    private final int y;
    private final int maxRadius;
    private final String text;
    private int age;
    private final int duration;

    public VisualEffect(Kind kind, int x, int y, int maxRadius, int duration, String text) {
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.maxRadius = maxRadius;
        this.duration = Math.max(1, duration);
        this.text = text;
    }

    public static VisualEffect frostBurst(int cx, int cy, int radius) {
        return new VisualEffect(Kind.FROST_BURST, cx, cy, radius, 18, null);
    }

    public static VisualEffect summonSigil(int cx, int cy) {
        return new VisualEffect(Kind.SUMMON_SIGIL, cx, cy, 46, 36, null);
    }

    public static VisualEffect goldText(int x, int y, String text) {
        return new VisualEffect(Kind.GOLD_TEXT, x, y, 0, 42, text);
    }

    /** Vẽ đồng xu xoay 7 frame vừa khít trong khung (x, y, width, height), không kèm chữ. */
    public static void drawCoin(Graphics graphics, int x, int y, int width, int height, int tick) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            if (COIN_FRAMES.length > 0) {
                int idx = Math.floorMod(tick / COIN_FRAME_TICKS, COIN_FRAMES.length);
                BufferedImage frame = COIN_FRAMES[idx];
                double scale = Math.min((double) width / frame.getWidth(), (double) height / frame.getHeight());
                int w = Math.max(1, (int) Math.round(frame.getWidth() * scale));
                int h = Math.max(1, (int) Math.round(frame.getHeight() * scale));
                int drawX = x + (width - w) / 2;
                int drawY = y + (height - h) / 2;
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g.drawImage(frame, drawX, drawY, w, h, null);
            } else {
                g.setColor(new Color(252, 206, 64));
                g.fillOval(x, y, width, height);
            }
        } finally {
            g.dispose();
        }
    }

    public void update() {
        age++;
    }

    public boolean isFinished() {
        return age >= duration;
    }

    public void draw(Graphics graphics) {
        if (isFinished()) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            float t = (float) age / duration;
            float alpha = Math.max(0f, 1f - t);
            Composite before = g.getComposite();
            g.setComposite(AlphaComposite.SrcOver.derive(alpha));
            switch (kind) {
                case FROST_BURST -> {
                    int r = (int) Math.round(14 + (maxRadius - 14) * t);
                    g.setColor(new Color(120, 224, 255, 110));
                    g.fillOval(x - r, y - r, r * 2, r * 2);
                    g.setColor(new Color(186, 245, 255));
                    g.setStroke(new BasicStroke(2.5f));
                    g.drawOval(x - r, y - r, r * 2, r * 2);
                    g.setColor(new Color(165, 130, 255));
                    g.setStroke(new BasicStroke(1.4f));
                    int inner = Math.max(6, r / 2);
                    g.drawOval(x - inner, y - inner, inner * 2, inner * 2);
                }
                case SUMMON_SIGIL -> {
                    int r = (int) Math.round(maxRadius * (0.4 + 0.6 * Math.sin(t * Math.PI)));
                    g.setColor(new Color(150, 46, 210, 110));
                    g.fillOval(x - r, y - r / 2, r * 2, r);
                    g.setColor(new Color(230, 96, 255));
                    g.setStroke(new BasicStroke(2.2f));
                    g.drawOval(x - r, y - r / 2, r * 2, r);
                    g.drawOval(x - r / 2, y - r / 4, r, r / 2);
                }
                case GOLD_TEXT -> {
                    int dy = (int) Math.round(t * 24);
                    g.setFont(new Font("Segoe UI", Font.BOLD, 13));
                    g.setColor(new Color(30, 20, 10));
                    g.drawString(text, x + 1, y - dy + 1);
                    g.setColor(new Color(255, 215, 88));
                    g.drawString(text, x, y - dy);
                }
                case KEY_BURST -> {
                    int r = (int) Math.round(18 + 56 * t);
                    g.setColor(new Color(255, 224, 112));
                    g.setStroke(new BasicStroke(3f));
                    g.drawOval(x - r, y - r, r * 2, r * 2);
                }
            }
            g.setComposite(before);
        } finally {
            g.dispose();
        }
    }

    private static BufferedImage[] loadSequence(String... paths) {
        BufferedImage[] raw = new BufferedImage[paths.length];
        int valid = 0;
        int commonW = -1;
        int commonH = -1;
        boolean sameSize = true;

        for (int i = 0; i < paths.length; i++) {
            BufferedImage img = load(paths[i]);
            raw[i] = img;
            if (img != null) {
                valid++;
                if (commonW == -1) {
                    commonW = img.getWidth();
                    commonH = img.getHeight();
                } else if (img.getWidth() != commonW || img.getHeight() != commonH) {
                    sameSize = false;
                }
            }
        }
        if (valid == 0) return new BufferedImage[0];

        BufferedImage[] result = new BufferedImage[valid];
        if (sameSize) {
            int left = commonW, top = commonH, right = -1, bottom = -1;
            for (BufferedImage img : raw) {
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
                for (BufferedImage img : raw) {
                    if (img != null) {
                        result[idx++] = img.getSubimage(left, top, right - left + 1, bottom - top + 1);
                    }
                }
                return result;
            }
        }

        int idx = 0;
        for (BufferedImage img : raw) {
            if (img != null) {
                result[idx++] = trim(img);
            }
        }
        return result;
    }

    private static BufferedImage load(String resource) {
        try (InputStream stream = VisualEffect.class.getResourceAsStream(resource)) {
            return stream == null ? null : ImageIO.read(stream);
        } catch (IOException exception) {
            System.err.println("Cannot load " + resource + ": " + exception.getMessage());
            return null;
        }
    }

    private static BufferedImage trim(BufferedImage image) {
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
        return right < left ? image : image.getSubimage(left, top, right - left + 1, bottom - top + 1);
    }
}