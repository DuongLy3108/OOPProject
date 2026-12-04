package entities.heroes;

import base.Hero;

/** A purchased stationary front-line unit; the world chooses its melee target. */
public class Warrior extends Hero {
    public static final int PRICE = 4;

    public Warrior(int x, int y) {
        super(x, y, 40, 44, PRICE, AttackRange.MELEE, "Warrior", new HeroStats[] {
            HeroStats.warrior(1), HeroStats.warrior(2), HeroStats.warrior(3)
        });
    }
}
