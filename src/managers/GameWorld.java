package managers;

import base.Hero;
import base.Monster;
import entities.heroes.Archer;
import entities.heroes.LeadKnight;
import entities.heroes.Mage;
import entities.heroes.Warrior;
import entities.monsters.TrainingMonster;
import java.awt.Rectangle;

/** A small, deterministic hero playtest. Campaign progression belongs to LevelManager. */
public class GameWorld {
    public static final Rectangle PLAY_AREA = new Rectangle(GridManager.GRID_START_X,
            GridManager.GRID_START_Y, GridManager.COLS * GridManager.CELL_SIZE,
            GridManager.ROWS * GridManager.CELL_SIZE);
    public static final int TOTAL_WAVES = 3;
    public static final int STARTING_GOLD = 10;

    private static final int[] WAVE_SIZE = {3, 4, 5};
    private static final int[] SPAWN_INTERVAL = {150, 120, 105};
    private static final int[] LANES = {2, 1, 3, 0, 4, 2, 1, 3, 0, 4, 2, 2};
    private final EntityManager entities = new EntityManager();
    private final GridManager grid = new GridManager();
    private final CollisionManager collisions = new CollisionManager();
    private LeadKnight leadKnight;
    private GameState state;
    private int gold;
    private int wave;
    private int kills;
    private int ticks;
    private int spawnedInWave;
    private int spawnTimer;
    private int globalSpawnCount;
    private String notice;

    public GameWorld() { restart(); }

    public void restart() {
        entities.clearAll();
        grid.resetGrid();
        int startX = grid.getCellCenterX(0) - 20;
        int startY = grid.getCellCenterY(2) - 22;
        leadKnight = new LeadKnight(startX, startY);
        leadKnight.setWorldBounds(new Rectangle(PLAY_AREA));
        entities.setMainCharacter(leadKnight);
        state = GameState.PLAYING;
        gold = STARTING_GOLD;
        wave = 1;
        kills = 0;
        ticks = 0;
        spawnedInWave = 0;
        globalSpawnCount = 0;
        spawnTimer = 180;
        notice = "Drag unit cards onto grass cells (or press 1/2/3). Right-click or WASD moves the Prince to a cell.";
    }

    public void update() {
        if (state != GameState.PLAYING) return;
        ticks++;
        spawnEnemies();
        entities.update();
        collisions.update(entities);
        for (Monster monster : entities.getMonsters()) {
            if (monster.isDead()) {
                gold += monster.getGoldReward();
                kills++;
            }
        }
        grid.releaseInactive(entities);
        entities.removeInactive();
        if (leadKnight.isDead()) {
            state = GameState.GAME_OVER;
            notice = "Your lead knight has fallen. Press R to try again.";
            return;
        }
        for (Monster monster : entities.getMonsters()) {
            if (monster.getX() <= PLAY_AREA.x) {
                state = GameState.GAME_OVER;
                leadKnight.stopMoving();
                notice = "A monster crossed the left defense line. Press R to retry.";
                return;
            }
        }
        if (spawnedInWave == WAVE_SIZE[wave - 1] && entities.getMonsters().isEmpty()) {
            if (wave == TOTAL_WAVES) {
                state = GameState.VICTORY;
                leadKnight.stopMoving();
                notice = "All three training waves defeated. Press R to play again.";
            } else {
                wave++;
                spawnedInWave = 0;
                spawnTimer = 180;
                gold += 3;
                notice = "Wave cleared: +3 gold. Prepare for wave " + wave + ".";
            }
        }
    }

    private void spawnEnemies() {
        if (spawnedInWave >= WAVE_SIZE[wave - 1]) return;
        if (--spawnTimer > 0) return;
        int row = LANES[globalSpawnCount % LANES.length];
        int y = GridManager.GRID_START_Y + row * GridManager.CELL_SIZE + 16;
        Monster monster;
        if (wave == TOTAL_WAVES && spawnedInWave == WAVE_SIZE[wave - 1] - 1) {
            monster = TrainingMonster.giant(PLAY_AREA.x + PLAY_AREA.width - 54, y - 7);
        } else {
            boolean fast = wave > 1 && spawnedInWave % 2 == 1;
            monster = new TrainingMonster(PLAY_AREA.x + PLAY_AREA.width - 46, y, fast);
        }
        entities.addMonster(monster);
        spawnedInWave++;
        globalSpawnCount++;
        spawnTimer = SPAWN_INTERVAL[wave - 1];
    }

    public void togglePause() {
        if (state == GameState.PLAYING) state = GameState.PAUSED;
        else if (state == GameState.PAUSED) state = GameState.PLAYING;
    }

    public void moveLeadTo(int x, int y) {
        if (state != GameState.PLAYING || leadKnight.isDead()) return;
        int row = grid.clampRowFromY(y);
        int col = grid.clampColFromX(x);
        moveLeadToCell(row, col);
    }

    public void moveLeadToCell(int row, int col) {
        if (state != GameState.PLAYING || leadKnight.isDead()) return;
        int clampedRow = Math.max(0, Math.min(GridManager.ROWS - 1, row));
        int clampedCol = Math.max(0, Math.min(GridManager.COLS - 1, col));
        if (grid.isBlocked(clampedRow, clampedCol)) {
            notice = "That cell is blocked.";
            return;
        }
        leadKnight.setMoveTarget(grid.getCellCenterX(clampedCol), grid.getCellCenterY(clampedRow));
    }

    public void moveLeadByCell(int dRow, int dCol) {
        if (state != GameState.PLAYING || leadKnight.isDead()) return;
        int curRow = grid.clampRowFromY(leadKnight.getTargetCenterY());
        int curCol = grid.clampColFromX(leadKnight.getTargetCenterX());
        moveLeadToCell(curRow + dRow, curCol + dCol);
    }

    public boolean placeWarrior(int row, int col) { return placeSupport(new Warrior(0, 0), row, col); }
    public boolean placeArcher(int row, int col) { return placeSupport(new Archer(0, 0), row, col); }
    public boolean placeMage(int row, int col) { return placeSupport(new Mage(0, 0), row, col); }

    private boolean placeSupport(Hero hero, int row, int col) {
        if (state != GameState.PLAYING) return false;
        if (!grid.canPlaceHero(row, col)) {
            notice = "Choose an empty cell inside the battlefield.";
            return false;
        }
        if (gold < hero.getPrice()) {
            notice = "Not enough gold: " + hero.getTypeName() + " costs " + hero.getPrice() + ".";
            return false;
        }
        if (!grid.placeHero(hero, row, col, entities)) return false;
        gold -= hero.getPrice();
        notice = hero.getTypeName() + " deployed. The lead knight can move through allies.";
        return true;
    }

    public boolean upgradeLead() {
        if (state != GameState.PLAYING || leadKnight.isDead()) return false;
        if (!leadKnight.canUpgrade()) {
            notice = "Your knight has reached the maximum tier: 3.";
            return false;
        }
        int price = leadKnight.nextUpgradeCost();
        if (gold < price) {
            notice = "Not enough gold: the next knight tier costs " + price + ".";
            return false;
        }
        // On the single game thread eligibility, payment, and transition are one command.
        leadKnight.upgradeLevel();
        gold -= price;
        notice = "Knight upgraded to tier " + leadKnight.getLevel() + ". Health percentage preserved.";
        return true;
    }

    public EntityManager getEntities() { return entities; }
    public GridManager getGrid() { return grid; }
    public LeadKnight getLeadKnight() { return leadKnight; }
    public GameState getState() { return state; }
    public int getGold() { return gold; }
    public int getWave() { return wave; }
    public int getKills() { return kills; }
    public int getTicks() { return ticks; }
    public String getNotice() { return notice; }
    public int getSpawnedInWave() { return spawnedInWave; }
}
