package entities.monsters;

import base.Monster;
import java.awt.Graphics;
import rendering.MonsterRenderer;

/** Enemy unit with sprite-backed rendering for Goblin, Runner, Giant, and Mini-Boss variants. */
public class TrainingMonster extends Monster {
    private final boolean fast;
    private final boolean giant;
    private final boolean miniBoss;
    private int animationTick;

    public TrainingMonster(int x, int y, boolean fast) { this(x, y, fast, false, false); }

    private TrainingMonster(int x, int y, boolean fast, boolean giant, boolean miniBoss) {
        super(x, y, giant ? 52 : fast ? 34 : 38, giant ? 54 : fast ? 38 : 42,
              miniBoss ? 720 : giant ? 450 : fast ? 50 : 85,
              miniBoss ? 24 : giant ? 20 : fast ? 7 : 10,
              giant ? 75 : fast ? 45 : 60, AttackRange.MELEE,
              fast ? 2 : 1, miniBoss ? 12 : giant ? 6 : 2, false);
        this.fast = fast;
        this.giant = giant;
        this.miniBoss = miniBoss;
    }

    public static TrainingMonster giant(int x, int y) {
        return new TrainingMonster(x, y, false, true, false);
    }

    public static TrainingMonster miniBoss(int x, int y) {
        return new TrainingMonster(x, y, false, true, true);
    }

    @Override
    public void update() {
        super.update();
        animationTick++;
    }

    public String getTypeName() { return miniBoss ? "Mini-Boss" : giant ? "Giant" : fast ? "Runner" : "Goblin"; }
    public boolean isFast() { return fast; }
    public boolean isGiant() { return giant; }
    public boolean isMiniBoss() { return miniBoss; }

    @Override
    public void draw(Graphics g) {
        MonsterRenderer.draw(g, this, animationTick);
    }
}
