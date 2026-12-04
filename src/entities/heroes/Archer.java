package entities.heroes;

import base.Hero;
import base.Monster;
import entities.projectiles.Arrow;

/** A stationary ranged unit. Projectile damage belongs to collision handling. */
public class Archer extends Hero {
    public static final int PRICE = 5;

    public Archer(int x, int y) {
        super(x, y, 40, 44, PRICE, AttackRange.RANGE, "Archer", new HeroStats[] {
            HeroStats.archer(1), HeroStats.archer(2), HeroStats.archer(3)
        });
    }

    /** Returns one new arrow or null. Do not call tryAttack before this method. */
    public Arrow fireAt(Monster target) {
        if (target == null || !getAttackRangeBox().intersects(target.getBounds())
                || !tryBeginAttack(target)) {
            return null;
        }
        onAttackStarted();
        int spawnX = facingRight ? x + width : x - Arrow.WIDTH;
        return new Arrow(spawnX, y + height / 2, damage, facingRight);
    }
}
