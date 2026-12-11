package entities.monsters;

import base.Monster;
import java.awt.Graphics;
import rendering.MonsterRenderer;

/** Enemy unit with sprite-backed rendering for Goblin, Runner, and Giant variants. */
public class TrainingMonster extends Monster {
    private final boolean fast;
    private final boolean giant;
    private int animationTick;

    public TrainingMonster(int x, int y, boolean fast) { this(x, y, fast, false); }

    private TrainingMonster(int x, int y, boolean fast, boolean giant) {
        super(x, y, giant ? 52 : fast ? 34 : 38, giant ? 54 : fast ? 38 : 42,
              giant ? 450 : fast ? 50 : 85, giant ? 20 : fast ? 7 : 10,
              giant ? 75 : fast ? 45 : 60, AttackRange.MELEE,
              fast ? 2 : 1, giant ? 6 : 2, false);
        this.fast = fast;
        this.giant = giant;
    }

    public static TrainingMonster giant(int x, int y) {
        return new TrainingMonster(x, y, false, true);
    }

    @Override
    public void update() {
        super.update();
        animationTick++;
    }

    public String getTypeName() { return giant ? "Giant" : fast ? "Runner" : "Goblin"; }
    public boolean isFast() { return fast; }
    public boolean isGiant() { return giant; }

    @Override
    public void draw(Graphics g) {
        MonsterRenderer.draw(g, this, animationTick);
    }
}
