package entities.projectiles;

import base.Projectile;
import java.awt.Color;
import java.awt.Graphics;

public class Arrow extends Projectile {

    public Arrow(int x, int y, int speed, int damage) {
        // x, y, width, height, speed, damage
        super(x, y, 28, 8, speed, damage);
    }

    @Override
    public void update() {
        if (!active) return;
        move();
    }

    @Override
    public void draw(Graphics g) {
        if (!active) return;

        // Thân mũi tên
        g.setColor(new Color(245, 200, 70));
        g.fillRect(x, y + 2, width - 6, 4);

        // Đầu mũi tên hướng sang phải
        g.setColor(Color.WHITE);
        int[] xPoints = { x + width - 6, x + width, x + width - 6 };
        int[] yPoints = { y, y + height / 2, y + height };
        g.fillPolygon(xPoints, yPoints, 3);
    }
}