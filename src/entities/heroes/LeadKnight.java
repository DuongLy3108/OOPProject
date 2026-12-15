package entities.heroes;

import base.Hero;
import interfaces.IMoveable;
import java.awt.Rectangle;

/** The player-controlled knight. Mouse destinations specify the hero's center. */
public class LeadKnight extends Hero implements IMoveable {
    private static final int UPGRADE_HEAL_AMOUNT = 60;

    private double preciseX;
    private double preciseY;
    private double targetX;
    private double targetY;
    private Rectangle worldBounds = new Rectangle(0, 0, 800, 600);
    private boolean moving;

    public LeadKnight(int x, int y) {
        super(x, y, 40, 44, 0, AttackRange.MELEE, "Knight", new HeroStats[] {
                HeroStats.knight(1), HeroStats.knight(2), HeroStats.knight(3)
        });
        preciseX = targetX = x;
        preciseY = targetY = y;
    }

    @Override
    public void upgradeLevel() {
        if (!canUpgrade()) {
            return;
        }
        super.upgradeLevel();
        setHp(hp + UPGRADE_HEAL_AMOUNT);
    }

    public void setMoveTarget(int centerX, int centerY) {
        if (isDead()) { return; }
        targetX = clampX(centerX - width / 2.0);
        targetY = clampY(centerY - height / 2.0);
        moving = Math.hypot(targetX - preciseX, targetY - preciseY) > 0.001;
    }

    public void setWorldBounds(Rectangle bounds) {
        if (bounds == null || bounds.width < width || bounds.height < height) {
            throw new IllegalArgumentException("World bounds must contain the whole knight");
        }
        worldBounds = new Rectangle(bounds);
        preciseX = clampX(preciseX);
        preciseY = clampY(preciseY);
        targetX = clampX(targetX);
        targetY = clampY(targetY);
        syncPixelPosition();
    }

    @Override
    public void update() {
        super.update();
        if (isDead()) {
            stopMoving();
        } else if (attackAnimationTicks == 0 && hurtAnimationTicks == 0) {
            move();
            state = moving ? HeroState.MOVING : HeroState.IDLE;
        }
    }

    @Override
    public void move() {
        if (!moving || isDead() || attackAnimationTicks > 0 || hurtAnimationTicks > 0) {
            return;
        }
        double dx = targetX - preciseX;
        double dy = targetY - preciseY;
        double distance = Math.hypot(dx, dy);
        double speed = getMoveSpeed();
        if (Math.abs(dx) > 0.001) { facingRight = dx > 0; }
        if (distance <= speed) {
            preciseX = targetX;
            preciseY = targetY;
            moving = false;
        } else {
            preciseX += dx / distance * speed;
            preciseY += dy / distance * speed;
        }
        preciseX = clampX(preciseX);
        preciseY = clampY(preciseY);
        syncPixelPosition();
    }

    @Override
    public Rectangle getAttackRangeBox() {
        int reach = getReach();
        return new Rectangle(x - reach, y - reach, width + reach * 2, height + reach * 2);
    }

    public void stopMoving() {
        moving = false;
        targetX = preciseX;
        targetY = preciseY;
        if (!isDead() && attackAnimationTicks == 0 && hurtAnimationTicks == 0) {
            state = HeroState.IDLE;
        }
    }

    public boolean isMoving() { return moving && !isDead(); }
    public int getTargetCenterX() { return (int) Math.round(targetX + width / 2.0); }
    public int getTargetCenterY() { return (int) Math.round(targetY + height / 2.0); }

    @Override
    public void setX(int x) {
        preciseX = clampX(x);
        this.x = (int) Math.round(preciseX);
        if (!moving) { targetX = preciseX; }
    }

    @Override
    public void setY(int y) {
        preciseY = clampY(y);
        this.y = (int) Math.round(preciseY);
        if (!moving) { targetY = preciseY; }
    }

    private double clampX(double value) {
        return Math.max(worldBounds.x, Math.min(value, worldBounds.x + worldBounds.width - width));
    }

    private double clampY(double value) {
        return Math.max(worldBounds.y, Math.min(value, worldBounds.y + worldBounds.height - height));
    }

    private void syncPixelPosition() {
        x = (int) Math.round(preciseX);
        y = (int) Math.round(preciseY);
    }
}