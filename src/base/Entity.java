package base;

import interfaces.IAttacker;
import interfaces.IDamageable;

/** A damageable actor. Cooldowns are measured in simulation ticks (60 Hz). */
public abstract class Entity extends GameObject implements IDamageable, IAttacker {

    public enum AttackRange {
        MELEE,
        RANGE
    }

    // Legacy API; active placement geometry is defined by GridManager.
    public static final int CELL_WIDTH = 80;
    public static final int SCREEN_WIDTH = 800;

    protected int hp;
    protected int maxHp;
    protected int damage;
    protected double cooldown;
    protected int attackTimer;
    protected AttackRange range;

    public Entity (int x, int y, int width, int height, int hp, int damage, double cooldown, AttackRange range) {
        super (x, y, width, height);
        this.maxHp = Math.max(1, hp);
        this.hp = this.maxHp;
        this.damage = Math.max(0, damage);
        this.cooldown = Math.max(1, cooldown);
        this.attackTimer = (int) Math.ceil(this.cooldown);
        this.range = range;
    }

    @Override
    public void update() {
        if (!isDead() && attackTimer < Math.ceil(cooldown)) {
            attackTimer++;
        }
    }

    @Override
    public void takeDamage (int damage) {
        if (damage > 0 && !isDead()) {
            this.hp = Math.max(0, this.hp - damage);
        }
    }

    @Override
    public boolean isDead() {
        return this.hp <= 0;
    }

    /** Range and target selection belong to the world's combat manager. */
    public boolean tryAttack(IDamageable target) {
        if (!tryBeginAttack(target)) {
            return false;
        }
        target.takeDamage(damage);
        return true;
    }

    /** Shared cooldown gate for direct attacks and projectile creation. */
    protected final boolean tryBeginAttack(IDamageable target) {
        if (target == null || target == this || target.isDead() || !canAttack()) {
            return false;
        }
        resetAttackTimer();
        return true;
    }

    @Override
    public void attack (IDamageable target) { tryAttack(target); }

    public boolean canAttack() {
        return !isDead() && attackTimer >= cooldown;
    }

    public void resetAttackTimer() {
        this.attackTimer = 0;
    }

    public void setHp (int hp) {
        this.hp = Math.max(0, Math.min(hp, maxHp));
    }

    public int getHp() { return hp; }
    public int getMaxHp() { return maxHp; }
    public int getDamage() { return damage; }
    public double getCooldown() { return cooldown; }
    public int getAttackTimer() { return attackTimer; }
    public AttackRange getRange() { return range; }
}
