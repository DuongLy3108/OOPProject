package entities.currency;

import base.GameObject;
import interfaces.ICollectible;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import rendering.VisualEffect;

/** Collectible bonus gold coin dropped on the battlefield for the Lead Knight to pick up. */
public class GoldCoin extends GameObject implements ICollectible {
    public static final int SIZE = 24;
    private static final int MAX_LIFETIME = 660; // 11 seconds at 60 Hz

    private final int amount;
    private boolean collected;
    private int age;

    public GoldCoin(int x, int y, int amount) {
        super(x, y, SIZE, SIZE);
        this.amount = Math.max(1, amount);
    }

    @Override
    public void update() {
        if (collected) return;
        age++;
        if (age >= MAX_LIFETIME) {
            collected = true;
        }
    }

    @Override
    public void collect() {
        collected = true;
    }

    @Override
    public boolean isCollected() {
        return collected;
    }

    public int getAmount() {
        return amount;
    }

    @Override
    public void draw(Graphics graphics) {
        if (collected) return;
        // Blink during final 2 seconds before despawn
        if (age > MAX_LIFETIME - 120 && (age / 8) % 2 == 1) return;

        Graphics2D g = (Graphics2D) graphics.create();
        try {
            int bob = (int) Math.round(Math.sin(age * 0.14) * 3);
            int drawY = y + bob;

            // Ground shadow
            g.setColor(new Color(0, 0, 0, 75));
            g.fillOval(x + 3, y + height - 4, width - 6, 6);

            // Subtle golden glow behind sprite
            g.setColor(new Color(255, 224, 92, 65));
            g.fillOval(x - 1, drawY - 1, width + 2, height + 2);

            // 7-frame animated pixel coin sprite (no text overlay)
            VisualEffect.drawCoin(g, x, drawY, width, height, age);
        } finally {
            g.dispose();
        }
    }
}