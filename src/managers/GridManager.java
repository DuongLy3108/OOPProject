package managers;

import base.Hero;
import entities.heroes.LeadKnight;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** Canonical board geometry and occupancy for stationary support heroes. */
public class GridManager {
    public static final int ROWS = 5;
    public static final int COLS = 9;
    public static final int CELL_SIZE = 80;
    public static final int GRID_START_X = 40;
    public static final int GRID_START_Y = 120;

    private Hero[][] heroGrid = new Hero[ROWS][COLS];
    private boolean[][] blockedCells = new boolean[ROWS][COLS];

    public Rectangle getBounds() {
        return new Rectangle(GRID_START_X, GRID_START_Y, COLS * CELL_SIZE, ROWS * CELL_SIZE);
    }

    public boolean isValidCell(int row, int col) {
        return row >= 0 && row < ROWS && col >= 0 && col < COLS;
    }

    public int getColFromX(int mouseX) {
        if (mouseX < GRID_START_X) return -1;
        int col = (mouseX - GRID_START_X) / CELL_SIZE;
        return col < COLS ? col : -1;
    }

    public int getRowFromY(int mouseY) {
        if (mouseY < GRID_START_Y) return -1;
        int row = (mouseY - GRID_START_Y) / CELL_SIZE;
        return row < ROWS ? row : -1;
    }

    public int getPixelX(int col) { return GRID_START_X + col * CELL_SIZE; }
    public int getPixelY(int row) { return GRID_START_Y + row * CELL_SIZE; }
    public int getCellCenterX(int col) { return getPixelX(col) + CELL_SIZE / 2; }
    public int getCellCenterY(int row) { return getPixelY(row) + CELL_SIZE / 2; }

    public int clampColFromX(int pixelX) {
        int col = Math.floorDiv(pixelX - GRID_START_X, CELL_SIZE);
        return Math.max(0, Math.min(COLS - 1, col));
    }

    public int clampRowFromY(int pixelY) {
        int row = Math.floorDiv(pixelY - GRID_START_Y, CELL_SIZE);
        return Math.max(0, Math.min(ROWS - 1, row));
    }

    public Hero getHeroAt(int row, int col) {
        if (!isValidCell(row, col)) return null;
        Hero hero = heroGrid[row][col];
        if (hero != null && hero.isDead()) heroGrid[row][col] = null;
        return heroGrid[row][col];
    }

    public boolean canPlaceHero(int row, int col) {
        return isValidCell(row, col) && getHeroAt(row, col) == null && !blockedCells[row][col];
    }

    public boolean placeHero(Hero hero, int row, int col, EntityManager entityManager) {
        if (hero == null || entityManager == null || hero instanceof LeadKnight
                || !canPlaceHero(row, col) || entityManager.getHeroes().contains(hero)) return false;
        hero.setX(getPixelX(col) + (CELL_SIZE - hero.getWidth()) / 2);
        hero.setY(getPixelY(row) + (CELL_SIZE - hero.getHeight()) / 2);
        heroGrid[row][col] = hero;
        entityManager.addHero(hero);
        return true;
    }

    public void releaseHero(Hero hero) {
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                if (heroGrid[row][col] == hero) heroGrid[row][col] = null;
            }
        }
    }

    public void releaseInactive(EntityManager entities) {
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                Hero hero = heroGrid[row][col];
                if (hero != null && (hero.isDead() || !entities.getHeroes().contains(hero))) {
                    heroGrid[row][col] = null;
                }
            }
        }
    }

    public void setBlockedCell(int row, int col, boolean blocked) {
        if (!isValidCell(row, col)) throw new IndexOutOfBoundsException("Cell outside board");
        blockedCells[row][col] = blocked;
    }

    public boolean isBlocked(int row, int col) {
        return isValidCell(row, col) && blockedCells[row][col];
    }

    public void draw(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                int x = getPixelX(col);
                int y = getPixelY(row);
                g.setColor((row + col) % 2 == 0 ? new Color(30, 49, 46) : new Color(33, 54, 49));
                g.fillRect(x, y, CELL_SIZE, CELL_SIZE);
                g.setColor(new Color(56, 77, 67));
                g.drawRect(x, y, CELL_SIZE, CELL_SIZE);
                g.setColor(new Color(37, 61, 53));
                g.fillRect(x + 12 + (row * 7 + col * 11) % 38, y + 55, 3, 9);
                g.fillRect(x + 17 + (row * 7 + col * 11) % 38, y + 59, 2, 6);
                if (blockedCells[row][col]) {
                    g.setColor(new Color(87, 98, 103));
                    g.fillRoundRect(x + 13, y + 22, CELL_SIZE - 26, CELL_SIZE - 31, 18, 18);
                }
            }
        }
        g.dispose();
    }

    public void resetGrid() {
        heroGrid = new Hero[ROWS][COLS];
        blockedCells = new boolean[ROWS][COLS];
    }
}
