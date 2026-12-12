package entities.monsters;

import base.Monster;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import managers.GridManager;
import rendering.CharacterArt;

/**
 * Final Boss of Stage 3: Demon Lord (Chúa Quỷ).
 * Holds position at the rightmost column guarding the Princess's cage, patrols lanes
 * vertically so ranged units across rows can engage him, and summons minions every 10 seconds.
 */
public class DemonLord extends Monster {
    public static final int DEFAULT_MAX_HP = 1800;
    public static final int SUMMON_INTERVAL_TICKS = 600; // 10 seconds at 60 Hz
    public static final int INITIAL_SUMMON_DELAY_TICKS = 180; // 3 seconds into fight
    public static final int CAST_WINDUP_TICKS = 45;

    private final int minPatrolY;
    private final int maxPatrolY;
    private double preciseY;
    private int patrolDir = 1;
    private int animationTick;
    private int summonTimer = INITIAL_SUMMON_DELAY_TICKS;
    private int castFlashTicks;
    private boolean summonTriggered;

    public DemonLord(int x, int y) {
        super(x, y, 64, 72, DEFAULT_MAX_HP, 22, 65, AttackRange.MELEE, 1, 50, false);
        this.preciseY = y;
        this.minPatrolY = GridManager.GRID_START_Y + 8;
        this.maxPatrolY = GridManager.GRID_START_Y + (GridManager.ROWS - 1) * GridManager.CELL_SIZE + 4;
    }

    @Override
    public void update() {
        super.update();
        if (isDead()) return;
        animationTick++;
        if (castFlashTicks > 0) {
            castFlashTicks--;
        }
        if (summonTimer > 0) {
            summonTimer--;
        }
        if (summonTimer <= 0) {
            summonTriggered = true;
            summonTimer = SUMMON_INTERVAL_TICKS;
            castFlashTicks = 30;
        }
    }

    @Override
    public void move() {
        if (isDead() || attacking) return;
        // Pause briefly when casting a summon so players can read the windup
        if (summonTimer <= CAST_WINDUP_TICKS || castFlashTicks > 0) return;

        double step = isSlowed() ? 0.42 : 0.85;
        preciseY += patrolDir * step;
        if (preciseY >= maxPatrolY) {
            preciseY = maxPatrolY;
            patrolDir = -1;
        } else if (preciseY <= minPatrolY) {
            preciseY = minPatrolY;
            patrolDir = 1;
        }
        this.y = (int) Math.round(preciseY);
    }

    /** Consumes the pending summon event once per trigger cycle. */
    public boolean pollSummonTriggered() {
        if (summonTriggered && !isDead()) {
            summonTriggered = false;
            return true;
        }
        return false;
    }

    public boolean isCastingSummon() {
        return !isDead() && (summonTimer <= CAST_WINDUP_TICKS || castFlashTicks > 0);
    }

    public int getSummonTimer() { return summonTimer; }
    public int getSummonCountdownSeconds() { return Math.max(0, (int) Math.ceil(summonTimer / 60.0)); }

    @Override
    public void draw(Graphics graphics) {
        if (isDead()) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            int cx = x + width / 2;
            int feet = y + height;
            boolean casting = isCastingSummon();
            int bob = (int) Math.round(Math.sin(animationTick * 0.14) * 2);

            // Dark boss aura ring
            g.setColor(casting ? new Color(196, 62, 255, 110) : new Color(135, 28, 72, 85));
            g.fillOval(cx - 34, feet - 12, 68, 18);
            g.setColor(casting ? new Color(236, 120, 255, 200) : new Color(198, 60, 108, 160));
            g.setStroke(new BasicStroke(2f));
            g.drawOval(cx - 34, feet - 12, 68, 18);

            // Pixel-art Demon Lord sprite
            CharacterArt.drawDemonLord(g, x - 6, y - 6 + bob, width + 12, height + 6, casting, animationTick);

            // Frost slow indicator if chilled by Mage
            if (isSlowed()) {
                g.setColor(new Color(120, 224, 255, 70));
                g.fillOval(cx - 36, feet - 16, 72, 22);
                g.setColor(new Color(180, 244, 255, 220));
                g.fillRoundRect(cx - 28, y - 14, (int) Math.round(56 * Math.min(1.0, getSlowTicks() / 180.0)), 3, 2, 2);
            }
        } finally {
            g.dispose();
        }
    }
}
