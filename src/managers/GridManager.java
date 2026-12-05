package managers;

import base.Entity;
import base.Hero;
import java.awt.Graphics;
import java.awt.Color;

public class GridManager {
    public static final int ROWS = 5;
    public static final int COLS = 9;
    public static final int CELL_SIZE = 80;

    public static final int GRID_START_X = 40;
    public static final int GRID_START_Y = 120;

    private Hero[][] heroGrid;
    private boolean[][] blockedCells; //dùng để cho màn có khối chặn block

    public GridManager() {
        heroGrid = new Hero[ROWS][COLS];
        blockedCells = new boolean[ROWS][COLS];
    }

    public int getColFromX(int mouseX) {
        if (mouseX < GRID_START_X) return -1;
        int col = (mouseX - GRID_START_X) / CELL_SIZE;
        return (col < COLS) ? col : -1;
    }

    public int getRowFromY(int mouseY) {
        if (mouseY < GRID_START_Y) return -1;
        int row = (mouseY - GRID_START_Y) / CELL_SIZE;
        return (row < ROWS) ? row : -1;
    }

    public int getPixelX(int col) {
        return GRID_START_X + (col * CELL_SIZE);
    }

    public int getPixelY(int row) {
        return GRID_START_Y + (row * CELL_SIZE);
    }

    public boolean canPlaceHero(int row, int col) {
        if (row < 0 || row >= ROWS || col < 0 || col >= COLS) return false;
        if (heroGrid[row][col] != null && heroGrid[row][col].isDead()) {
            heroGrid[row][col] = null;
        }
        return heroGrid[row][col] == null && !blockedCells[row][col];
    }

    public boolean placeHero(Hero hero, int row, int col, EntityManager entityManager) {
        if (!canPlaceHero(row, col)) return false;

        hero.setX(getPixelX(col));
        hero.setY(getPixelY(row));
        heroGrid[row][col] = hero;
        entityManager.addHero(hero);
        return true;
    }

    public void setBlockedCell(int row, int col, boolean blocked) {
        if (row <= ROWS && col <= COLS) {
            blockedCells[row][col] = blocked;
        }
    }

    // Vẽ bàn cờ mẫu theo AI
    public void draw(Graphics g) {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int x = getPixelX(c);
                int y = getPixelY(r);

                // Tô màu xen kẽ bàn cờ
                if ((r + c) % 2 == 0) {
                    g.setColor(new Color(46, 168, 46));
                } else {
                    g.setColor(new Color(34, 139, 34));
                }
                g.fillRect(x, y, CELL_SIZE, CELL_SIZE);

                // Vẽ tảng đá màu xám nếu ô đó bị khóa (Màn 7)
                if (blockedCells[r][c]) {
                    g.setColor(Color.DARK_GRAY);
                    g.fillOval(x + 10, y + 15, CELL_SIZE - 20, CELL_SIZE - 30);
                }

                // Viền mờ chia ô
                g.setColor(new Color(0, 100, 0, 80));
                g.drawRect(x, y, CELL_SIZE, CELL_SIZE);
            }
        }
    }

    public void resetGrid() {
        heroGrid = new Hero[ROWS][COLS];
        blockedCells = new boolean[ROWS][COLS];
    }
}
