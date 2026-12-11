package entities.heroes;

import base.Hero;
import base.Monster;
import entities.projectiles.MagicBall;

/** A stationary ranged spellcaster: same range as Archer, higher damage, longer cooldown. */
public class Mage extends Hero {
    public static final int PRICE = 7;

    public Mage(int x, int y) {
        super(x, y, 40, 44, PRICE, AttackRange.RANGE, "Mage", new HeroStats[] {
            HeroStats.mage(1), HeroStats.mage(2), HeroStats.mage(3)
        });
    }

    /** Returns one new magic ball or null. Do not call tryAttack before this method. */
    public MagicBall fireAt(Monster target) {
        if (target == null || !getAttackRangeBox().intersects(target.getBounds())
                || !tryBeginAttack(target)) {
            return null;
        }
        onAttackStarted();
        int spawnX = facingRight ? x + width : x - MagicBall.WIDTH;
        return new MagicBall(spawnX, y + (height - MagicBall.HEIGHT) / 2, damage, facingRight);
    }
}
