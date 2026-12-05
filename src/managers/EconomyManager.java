package managers;

public class EconomyManager {
    private int gold;
    private int mana;

    public EconomyManager(int initialGold) {
        this(initialGold, 0);
    }

    public EconomyManager(int initialGold, int initialMana) {
        this.gold = Math.max(0, initialGold);
        this.mana = Math.max(0, initialMana);
    }

    public int getGold() {
        return gold;
    }

    public int getMana() {
        return mana;
    }

    public void addGold(int amount) {
        if (amount > 0) {
            gold += amount;
        }
    }

    public boolean canAffordGold(int cost) {
        return cost >= 0 && gold >= cost;
    }

    public boolean spendGold(int cost) {
        if (!canAffordGold(cost)) {
            return false;
        }
        gold -= cost;
        return true;
    }

    public void addMana(int amount) {
        if (amount > 0) {
            mana += amount;
        }
    }

    public boolean spendMana(int cost) {
        if (cost < 0 || mana < cost) {
            return false;
        }
        mana -= cost;
        return true;
    }

    public void reset(int initialGold, int initialMana) {
        this.gold = Math.max(0, initialGold);
        this.mana = Math.max(0, initialMana);
    }
}