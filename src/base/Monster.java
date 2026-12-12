package base;

import interfaces.IMoveable;

import java.awt.*;

public abstract class Monster extends Entity implements IMoveable {
    protected int speed;
    protected int goldReward;
    protected boolean isManaCarrier;
    protected boolean attacking = false;
    private int slowTicks = 0;
    private double slowMoveAccumulator = 0.0;

    public Monster (int x, int y, int width, int height, int hp, int damage, double cooldown, AttackRange range, int speed, int goldReward, boolean isManaCarrier) {
        super (x, y, width, height, hp, damage, cooldown, range);
        this.speed = Math.max(0, speed);
        this.goldReward = Math.max(0, goldReward);
        this.isManaCarrier = isManaCarrier;
    }

    @Override
    public void update() {
        super.update();
        if (slowTicks > 0) { slowTicks--; }
        if (!isDead() && !attacking) { move(); }
    }

    @Override
    public void move() {
        if (!isDead() && !attacking) {
            if (slowTicks > 0) {
                slowMoveAccumulator += speed * 0.5;
                int step = (int) slowMoveAccumulator;
                slowMoveAccumulator -= step;
                this.x -= step;
            } else {
                slowMoveAccumulator = 0.0;
                this.x -= speed;
            }
        }
    }

    public void applySlow(int durationTicks) {
        if (!isDead() && durationTicks > 0) {
            this.slowTicks = Math.max(this.slowTicks, durationTicks);
        }
    }

    public boolean isSlowed() { return slowTicks > 0; }
    public int getSlowTicks() { return slowTicks; }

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
