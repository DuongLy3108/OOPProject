package entities.projectiles;

import base.Projectile;
import java.awt.Color;
import java.awt.Graphics;

public class Arrow extends Projectile {
    public static final int WIDTH = 18;
    public static final int HEIGHT = 5;
    private final boolean facingRight;

    public Arrow(int x, int y, int damage, boolean facingRight) {
        super(x, y, WIDTH, HEIGHT, facingRight ? 9 : -9, damage);
        this.facingRight = facingRight;
    }

    @Override
    public void draw(Graphics g) {
        if (!active) { return; }
        g.setColor(new Color(234, 197, 108));
        g.fillRect(x + 2, y + 2, width - 4, 2);
        g.setColor(new Color(218, 236, 238));
        int tip = facingRight ? x + width : x;
        int base = facingRight ? tip - 6 : tip + 6;
        g.fillPolygon(new int[] {tip, base, base}, new int[] {y + 2, y - 1, y + 5}, 3);
    }
}
