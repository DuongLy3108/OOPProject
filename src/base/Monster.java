package base;

import interfaces.IMoveable;

import java.awt.*;

public abstract class Monster extends Entity implements IMoveable {
    protected int speed;
    protected int goldReward;
    protected boolean isManaCarrier;
    protected boolean attacking = false;

    public Monster (int x, int y, int width, int height, int hp, int damage, double cooldown, AttackRange range, int speed, int goldReward, boolean isManaCarrier) {
        super (x, y, width, height, hp, damage, cooldown, range);
        this.speed = Math.max(0, speed);
        this.goldReward = Math.max(0, goldReward);
        this.isManaCarrier = isManaCarrier;
    }

    @Override
    public void update() {
        super.update();
        if (!isDead() && !attacking) { move(); }
    }

    @Override
    public void move() {
        if (!isDead() && !attacking) { this.x -= speed; }
    }

    public Rectangle getAttackRangeBox() {
        if (this.range == AttackRange.MELEE) {
            return new Rectangle (this.x - 8, this.y, this.width + 8, this.height);
        } else {
            return new Rectangle (0, this.y, this.x, this.height);
        }
    }

    public void setSpeed (int speed) { this.speed = Math.max(0, speed); }
    public int getSpeed() { return speed; }
    public int getGoldReward() { return goldReward; }
    public boolean isManaCarrier() { return isManaCarrier; }
    public boolean isAttacking() { return attacking; }
    public void setAttacking(boolean attacking) { this.attacking = attacking; }
}
