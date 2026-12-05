package base;

import entities.heroes.HeroState;
import entities.heroes.HeroStats;
import interfaces.IDamageable;
import java.awt.Graphics;
import java.awt.Rectangle;
import rendering.HeroRenderer;

public abstract class Hero extends Entity {
    public static final int MAX_LEVEL = 3;
    protected final int price;
    protected int level = 1;
    protected HeroState state = HeroState.IDLE;
    protected boolean facingRight = true;
    protected int animationTick;
    protected int attackAnimationTicks;
    protected int hurtAnimationTicks;
    private final String typeName;
    private final HeroStats[] tiers;

    protected Hero(int x, int y, int width, int height, int price, AttackRange range,
                   String typeName, HeroStats[] tiers) {
        super(x, y, width, height, tiers[0].maxHp(), tiers[0].damage(),
              tiers[0].cooldownTicks(), range);
        if (tiers.length != MAX_LEVEL) {
            throw new IllegalArgumentException("A hero needs exactly three stat tiers");
        }
        this.price = Math.max(0, price);
        this.typeName = typeName;
        this.tiers = tiers.clone();
    }

    /** Compatibility constructor for custom heroes using the original API. */
    public Hero (int x, int y, int width, int height, int hp, int price, int damage, double cooldown, AttackRange range) {
        this(x, y, width, height, price, range, "Hero", new HeroStats[] {
            new HeroStats(hp, damage, (int) Math.ceil(cooldown), 0, 48, 6),
            new HeroStats(hp + 40, damage + 8, (int) Math.ceil(cooldown), 0, 52, 10),
            new HeroStats(hp + 90, damage + 18, (int) Math.ceil(cooldown), 0, 56, 0)
        });
    }

    @Override
    public void update() {
        super.update();
        animationTick++;
        if (isDead()) {
            state = HeroState.DEAD;
            return;
        }
        if (attackAnimationTicks > 0) { attackAnimationTicks--; }
        if (hurtAnimationTicks > 0) { hurtAnimationTicks--; }
        if (hurtAnimationTicks > 0) {
            state = HeroState.HURT;
        } else if (attackAnimationTicks > 0) {
            state = HeroState.ATTACKING;
        } else {
            state = HeroState.IDLE;
        }
    }

    @Override
    public boolean tryAttack(IDamageable target) {
        if (!super.tryAttack(target)) { return false; }
        onAttackStarted();
        return true;
    }

    protected void onAttackStarted() {
        attackAnimationTicks = 12;
        animationTick = 0;
        state = HeroState.ATTACKING;
    }

    @Override
    public void takeDamage(int amount) {
        int previousHp = hp;
        super.takeDamage(amount);
        if (isDead()) {
            state = HeroState.DEAD;
        } else if (hp < previousHp) {
            hurtAnimationTicks = 6;
            state = HeroState.HURT;
        }
    }

    public Rectangle getAttackRangeBox() {
        int reach = getReach();
        return facingRight
                ? new Rectangle(x + width, y, reach, height)
                : new Rectangle(x - reach, y, reach, height);
    }

    public boolean canUpgrade() { return !isDead() && level < MAX_LEVEL; }
    public int nextUpgradeCost() { return canUpgrade() ? getStats().upgradePrice() : 0; }

    /** The world pays the cost. Upgrading preserves the living hero's HP ratio. */
    public void upgradeLevel() {
        if (!canUpgrade()) { return; }
        double hpRatio = (double) hp / maxHp;
        level++;
        HeroStats stats = getStats();
        maxHp = stats.maxHp();
        hp = Math.max(1, Math.min(maxHp, (int) Math.round(hpRatio * maxHp)));
        damage = stats.damage();
        cooldown = stats.cooldownTicks();
        attackTimer = Math.min(attackTimer, stats.cooldownTicks());
    }

    @Override
    public void draw(Graphics g) { HeroRenderer.draw(g, this); }

    public HeroStats getStats() { return tiers[level - 1]; }
    public int getPrice() { return price; }
    public int getLevel() { return level; }
    public String getTypeName() { return typeName; }
    public int getReach() { return getStats().reach(); }
    public double getMoveSpeed() { return getStats().moveSpeed(); }
    public HeroState getState() { return isDead() ? HeroState.DEAD : state; }
    public int getAnimationTick() { return animationTick; }
    public boolean isFacingRight() { return facingRight; }
    public void setFacingRight(boolean facingRight) { this.facingRight = facingRight; }
}
