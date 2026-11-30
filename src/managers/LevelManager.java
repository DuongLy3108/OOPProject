package managers;

import base.Monster;
import java.util.List;

public class LevelManager {
    public static final int MAIN_LEVEL_COUNT = 5;
    public static final int EVENT_LEVEL_COUNT = 1;
    public static final int TOTAL_LEVEL_COUNT = MAIN_LEVEL_COUNT + EVENT_LEVEL_COUNT;
    public static final double LOSE_LINE_X = 40;

    private int currentLevel = 1;
    private WaveProvider waveProvider;

    public LevelManager() {
        this.waveProvider = waveProvider;
    }

    public int getCurrentLevel() {
        return currentLevel;
    }

    public boolean isEventLevel() {
        return currentLevel > MAIN_LEVEL_COUNT;
    }

    public boolean hasNextLevel() {
        return currentLevel < TOTAL_LEVEL_COUNT;
    }

    public void setWaveProvider(WaveProvider waveProvider) {
        this.waveProvider = waveProvider;
    }

    public void loadLevel(int level, GridManager gridManager, EntityManager entityManager) {
        this.currentLevel = Math.max(1, Math.min(level, TOTAL_LEVEL_COUNT));

        if (gridManager != null) {
            gridManager.resetGrid();
        }
        if (entityManager != null) {
            entityManager.clearAll();
        }

        if (waveProvider != null) {
            waveProvider.loadWavesForLevel(this.currentLevel);
        }

        if (isEventLevel() && gridManager != null) {
            gridManager.setBlockedCell(1, 4, true);
            gridManager.setBlockedCell(3, 4, true);
        }
    }

    public void nextLevel(GridManager gridManager, EntityManager entityManager) {
        if (hasNextLevel()) {
            loadLevel(currentLevel + 1, gridManager, entityManager);
        }
    }

    public void restartLevel(GridManager gridManager, EntityManager entityManager) {
        loadLevel(currentLevel, gridManager, entityManager);
    }

    public GameState checkGameStatus(EntityManager entityManager, boolean allWavesSpawned) {
        if (entityManager == null) {
            return GameState.PLAYING;
        }

        List<Monster> monsters = entityManager.getMonsters();
        for (Monster m : monsters) {
            if (m != null && !m.isDead() && m.getX() <= LOSE_LINE_X) {
                return GameState.GAME_OVER;
            }
        }

        boolean allWavesFinished = (waveProvider != null) && waveProvider.isAllWavesFinished();
        if (allWavesFinished && monsters.isEmpty()) {
            return GameState.VICTORY;
        }

        return GameState.PLAYING;
    }
}
