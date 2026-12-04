package entities.monsters;

import base.Monster;
import java.awt.Color;
import java.awt.Graphics;

/** Original primitive enemy art for the hero practice arena. */
public class TrainingMonster extends Monster {
    private final boolean fast;
    private final boolean giant;
    private int animationTick;

    public TrainingMonster(int x, int y, boolean fast) { this(x, y, fast, false); }

    private TrainingMonster(int x, int y, boolean fast, boolean giant) {
        super(x, y, giant ? 52 : fast ? 34 : 38, giant ? 54 : fast ? 38 : 42,
              giant ? 450 : fast ? 50 : 85, giant ? 20 : fast ? 7 : 10,
              giant ? 75 : fast ? 45 : 60, AttackRange.MELEE,
              fast ? 2 : 1, giant ? 6 : 2, false);
        this.fast = fast;
        this.giant = giant;
    }

    public static TrainingMonster giant(int x, int y) {
        return new TrainingMonster(x, y, false, true);
    }

    @Override
    public void update() {
        super.update();
        animationTick++;
    }

    public String getTypeName() { return giant ? "Giant" : fast ? "Runner" : "Goblin"; }
    public boolean isFast() { return fast; }
    public boolean isGiant() { return giant; }

    @Override
    public void draw(Graphics g) {
        if (isDead()) { return; }
        int bob = attacking ? 0 : (animationTick / 12) % 2;
        int headY = y + 3 + bob;
        Color skin = giant ? new Color(170, 100, 128)
                : fast ? new Color(179, 145, 83) : new Color(105, 153, 102);
        g.setColor(new Color(15, 22, 26, 100));
        g.fillOval(x - 2, y + height - 6, width + 4, 10);
        g.setColor(new Color(44, 44, 58));
        g.fillRect(x + 7, y + height - 16, 9, 16);
        g.fillRect(x + width - 16, y + height - 16, 9, 16);
        g.setColor(new Color(87, 61, 68));
        g.fillRect(x + 4, y + height / 2, width - 8, height / 2 - 8);
        g.setColor(skin.darker());
        g.fillRect(x + 1, headY + 5, width - 2, height / 2 - 1);
        g.setColor(skin);
        g.fillRect(x + 6, headY, width - 12, height / 2 + 4);
        g.fillRect(x - 3, headY + 7, 8, 8);
        g.setColor(new Color(246, 224, 162));
        g.fillRect(x + 6, headY + 8, 6, 4);
        g.setColor(new Color(36, 27, 35));
        g.fillRect(x + 6, headY + 9, 2, 3);
        g.fillRect(x + 6, headY + 18, 11, 3);
        g.setColor(new Color(119, 102, 94));
        g.fillRect(x - 5, y + height / 2 + 4, 6, height / 2 - 2);
        g.setColor(new Color(182, 185, 172));
        g.fillRect(x - 9, y + height / 2, 14, 9);
        g.setColor(new Color(28, 31, 42));
        g.fillRect(x - 1, y - 9, width + 2, 5);
        g.setColor(new Color(218, 104, 113));
        g.fillRect(x, y - 8, Math.max(0, (width * hp) / maxHp), 3);
    }
}
