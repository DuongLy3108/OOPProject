package entities.heroes;

/** The single balance table. Cooldowns use 60 Hz ticks; speed uses pixels per tick. */
public record HeroStats(int maxHp, int damage, int cooldownTicks, double moveSpeed,
                        int reach, int upgradePrice) {
    private static final HeroStats[] KNIGHT = {
        new HeroStats(180, 22, 45, 3.0, 72, 6),
        new HeroStats(250, 33, 41, 3.15, 76, 10),
        new HeroStats(340, 48, 36, 3.3, 82, 0)
    };
    private static final HeroStats[] WARRIOR = {
        new HeroStats(120, 18, 60, 0, 42, 6),
        new HeroStats(170, 27, 54, 0, 48, 10),
        new HeroStats(235, 40, 48, 0, 54, 0)
    };
    private static final HeroStats[] ARCHER = {
        new HeroStats(70, 12, 75, 0, 800, 6),
        new HeroStats(100, 18, 66, 0, 800, 10),
        new HeroStats(140, 27, 57, 0, 800, 0)
    };
    private static final HeroStats[] MAGE = {
        new HeroStats(65, 25, 135, 0, 800, 6),
        new HeroStats(95, 38, 120, 0, 800, 10),
        new HeroStats(130, 56, 105, 0, 800, 0)
    };

    public HeroStats {
        if (maxHp <= 0 || damage < 0 || cooldownTicks <= 0 || !Double.isFinite(moveSpeed)
                || moveSpeed < 0 || reach <= 0 || upgradePrice < 0) {
            throw new IllegalArgumentException("Invalid hero stats");
        }
    }

    public static HeroStats knight(int tier) { return at(KNIGHT, tier); }
    public static HeroStats warrior(int tier) { return at(WARRIOR, tier); }
    public static HeroStats archer(int tier) { return at(ARCHER, tier); }
    public static HeroStats mage(int tier) { return at(MAGE, tier); }

    private static HeroStats at(HeroStats[] tiers, int tier) {
        if (tier < 1 || tier > 3) {
            throw new IllegalArgumentException("Hero tier must be between 1 and 3");
        }
        return tiers[tier - 1];
    }
}
