package rendering;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** Lightweight transient visual effect (frost splash rings, boss summon sigils, floating text). */
public class VisualEffect {
    public enum Kind { FROST_BURST, SUMMON_SIGIL, GOLD_TEXT, KEY_BURST }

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
}
