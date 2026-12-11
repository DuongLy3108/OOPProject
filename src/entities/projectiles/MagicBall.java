package entities.projectiles;

import base.Projectile;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;

/** Arcane projectile fired by the Mage hero. */
public class MagicBall extends Projectile {
    public static final int WIDTH = 16;
    public static final int HEIGHT = 16;
    private final boolean facingRight;
    private int animTick;

    public MagicBall(int x, int y, int damage, boolean facingRight) {
        super(x, y, WIDTH, HEIGHT, facingRight ? 7 : -7, damage);
        this.facingRight = facingRight;
    }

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

            // Trailing arcane sparks
            g.setColor(new Color(147, 92, 238, 120));
            g.fillOval(cx + tailDir * 10 - 5, cy - 5, 10, 10);
            g.setColor(new Color(186, 134, 255, 170));
            g.fillOval(cx + tailDir * 6 - 4, cy - 4, 8, 8);

            // Outer glow
            g.setColor(new Color(128, 72, 232, 160));
            g.fillOval(x - 2 - pulse, y - 2 - pulse, width + 4 + pulse * 2, height + 4 + pulse * 2);

            // Core orb
            g.setColor(new Color(172, 118, 255));
            g.fillOval(x, y, width, height);
            g.setColor(new Color(120, 232, 255));
            g.fillOval(x + 3, y + 3, width - 6, height - 6);
            g.setColor(new Color(242, 252, 255));
            g.fillOval(x + 5, y + 5, width - 10, height - 10);
        } finally {
            g.dispose();
        }
    }
}
