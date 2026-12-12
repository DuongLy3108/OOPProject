package entities.projectiles;

import base.Projectile;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** Frost-arcane projectile fired by the Mage hero: slows enemies and deals splash damage. */
public class MagicBall extends Projectile {
    public static final int WIDTH = 16;
    public static final int HEIGHT = 16;
    public static final int SPLASH_RADIUS = 92;
    public static final int SLOW_DURATION_TICKS = 180;
    private final boolean facingRight;
    private int animTick;

    public MagicBall(int x, int y, int damage, boolean facingRight) {
        super(x, y, WIDTH, HEIGHT, facingRight ? 7 : -7, damage);
        this.facingRight = facingRight;
    }

    public int getSplashRadius() { return SPLASH_RADIUS; }
    public int getSplashDamage() { return Math.max(1, (int) Math.round(damage * 0.6)); }
    public int getSlowDurationTicks() { return SLOW_DURATION_TICKS; }

    @Override
    public void update() {
        super.update();
        if (active) { animTick++; }
    }

    @Override
    public void draw(Graphics graphics) {
        if (!active) { return; }
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            int cx = x + width / 2;
            int cy = y + height / 2;
            int tailDir = facingRight ? -1 : 1;
            int pulse = (animTick / 4) % 2;

            // Trailing frost-arcane sparks
            g.setColor(new Color(98, 206, 255, 130));
            g.fillOval(cx + tailDir * 11 - 5, cy - 5, 10, 10);
            g.setColor(new Color(165, 128, 255, 175));
            g.fillOval(cx + tailDir * 6 - 4, cy - 4, 8, 8);

            // Outer frost aura
            g.setColor(new Color(88, 198, 255, 165));
            g.fillOval(x - 2 - pulse, y - 2 - pulse, width + 4 + pulse * 2, height + 4 + pulse * 2);

            // Core ice-arcane orb
            g.setColor(new Color(110, 218, 255));
            g.fillOval(x, y, width, height);
            g.setColor(new Color(172, 240, 255));
            g.fillOval(x + 3, y + 3, width - 6, height - 6);
            g.setColor(new Color(245, 253, 255));
            g.fillOval(x + 5, y + 5, width - 10, height - 10);
        } finally {
            g.dispose();
        }
    }
}
