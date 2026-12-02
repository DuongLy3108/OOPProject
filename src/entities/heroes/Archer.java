package entities.heroes;

import base.Hero;
import base.Projectile;
import entities.projectiles.Arrow;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

public class Archer extends Hero {
    private final BufferedImage sprite;
    private final int arrowSpeed;

    private static final long ATTACK_COOLDOWN_NS = 3_500_000_000L; // 2.0 giây
    private long lastAttackTimeNs = 0L;

    public Archer(int x, int y, BufferedImage sprite) {
        super(x, y, 56, 56, 120, 100, 20, 60.0, AttackRange.RANGE);
        this.sprite = sprite;
        this.arrowSpeed = 7;
    }
    

    public Archer(int x, int y) {
        this(x, y, null);
    }

   public void update(List<Projectile> projectiles) {
        if (isDead()) {
            return;
        }

        update();

        long now = System.nanoTime();
        if (projectiles != null && (lastAttackTimeNs == 0L || now - lastAttackTimeNs >= ATTACK_COOLDOWN_NS)) {
            shoot(projectiles);
            lastAttackTimeNs = now;
        }
    }

    @Override
    public void update() {
        if (isDead()) {
            return;
        }
        this.attackTimer++;
    }

    private void shoot(List<Projectile> projectiles) {
        int arrowHeight = 8;
        int spawnX = this.x + this.width;
        int spawnY = this.y + (this.height - arrowHeight) / 2;

        projectiles.add(new Arrow(spawnX, spawnY, arrowSpeed, this.damage));
    }

    @Override
public void draw(Graphics g) {
    if (isDead()) {
        return;
    }

    Graphics2D g2d = (Graphics2D) g;

    if (sprite != null) {
        double aspectRatio = (double) sprite.getHeight() / sprite.getWidth();
        int drawWidth = width;
        int drawHeight = (int) Math.round(drawWidth * aspectRatio);

        // Giới hạn chiều cao không vượt quá khung nhân vật quá nhiều, canh theo đáy (y + height)
        if (drawHeight > height + 16) {
            drawHeight = height + 16;
            drawWidth = (int) Math.round(drawHeight / aspectRatio);
        }

        int drawX = x + (width - drawWidth) / 2;
        int drawY = y + height - drawHeight;

        g2d.drawImage(sprite, drawX, drawY, drawWidth, drawHeight, null);
    } else {
        g2d.setColor(new Color(70, 130, 180));
        g2d.fillRect(x, y, width, height);

        g2d.setColor(Color.WHITE);
        g2d.drawRect(x, y, width, height);
    }

    drawHealthBar(g2d);
}

    private void drawHealthBar(Graphics2D g2d) {
        int barWidth = width;
        int barHeight = 6;
        int barX = x;
        int barY = y - 10;

        g2d.setColor(new Color(50, 50, 50));
        g2d.fillRect(barX, barY, barWidth, barHeight);

        double ratio = maxHp > 0 ? Math.max(0.0, (double) hp / maxHp) : 0.0;
        g2d.setColor(new Color(80, 200, 120));
        g2d.fillRect(barX, barY, (int) Math.round(barWidth * ratio), barHeight);
    }
}