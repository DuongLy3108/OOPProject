package core;

import managers.EntityManager;
import managers.GridManager;

import javax.swing.JPanel;
import java.awt.*;

public class GamePanel extends JPanel {
    public static final int SCREEN_WIDTH = 800;
    public static final int SCREEN_HEIGHT = 600;

    private GameEngine gameEngine;
    private InputHandler inputHandler;

    private GridManager gridManager;
    private EntityManager entityManager;

    //Tester
    private double testLeaderX = 100;
    private double testLeaderY = 250;
    private int leaderSize = 50;
    private double testSpeed = 4.0;

    private int targetRow = 2;
    private int targetCol = 0;

    public GamePanel() {
        this.setPreferredSize(new Dimension(SCREEN_WIDTH, SCREEN_HEIGHT));
        this.setBackground(Color.BLACK);
        this.setDoubleBuffered(true);

        gridManager = new GridManager();
        entityManager = new EntityManager();

        int offset = (GridManager.CELL_SIZE - leaderSize) / 2;
        testLeaderX = gridManager.getPixelX(targetCol) + offset;
        testLeaderY = gridManager.getPixelY(targetRow) + offset;

        inputHandler = new InputHandler();
        inputHandler.targetX = (int) testLeaderX;
        inputHandler.targetY = (int) testLeaderY;

        this.addMouseListener(inputHandler);
        this.addKeyListener(inputHandler);
        this.setFocusable(true);

        gameEngine = new GameEngine(this);
    }

    public void startGame() {
        gameEngine.start();
    }

    public void updateLogic() {
        if (inputHandler.isPaused) {
            return;
        }

        int clickedRow = gridManager.getRowFromY(inputHandler.targetY);
        int clickedCol = gridManager.getColFromX(inputHandler.targetX);
        if (clickedRow != -1 && clickedCol != -1 && gridManager.canPlaceHero(clickedRow, clickedCol)) {
            targetRow = clickedRow;
            targetCol = clickedCol;
        }

        int offset = (GridManager.CELL_SIZE - leaderSize) /2;
        double destX = gridManager.getPixelX(targetCol) + offset;
        double destY = gridManager.getPixelY(targetRow) + offset;

        double dx = destX - testLeaderX;
        double dy = destY - testLeaderY;
        double distance = Math.sqrt(dx * dx + dy * dy);

        if (distance > testSpeed) {
            testLeaderX += (dx / distance) * testSpeed;
            testLeaderY += (dy / distance) * testSpeed;
        } else {
            testLeaderX = destX;
            testLeaderY = destY;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        gridManager.draw(g);

        g.setColor(new Color(255, 255, 255, 100));
        g.drawRect(gridManager.getPixelX(targetCol), gridManager.getPixelY(targetRow),
                GridManager.CELL_SIZE, GridManager.CELL_SIZE);

        entityManager.draw(g);

        // Lead Character
        g.setColor(Color.YELLOW);
        g.fillRect((int) testLeaderX, (int) testLeaderY, leaderSize, leaderSize);

        if (inputHandler.isPaused) {
            g.setColor(new Color(255, 182, 193, 150));
            g.fillRect(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);

            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.BOLD, 40 ));
            g.drawString("GAME PAUSED", 260, 300);
        }
    }
    public InputHandler getInputHandler() { return inputHandler; }
    public GridManager getGridManager() { return gridManager; }
    public EntityManager getEntityManager() { return entityManager; }
}
