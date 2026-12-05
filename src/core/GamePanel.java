package core;

import base.Projectile;
import entities.heroes.Archer;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.JPanel;

public class GamePanel extends JPanel {
    public static final int SCREEN_WIDTH = 800;
    public static final int SCREEN_HEIGHT = 600;

    private static final int GRID_START_X = 110;
    private static final int GRID_START_Y = 120;
    private static final int CELL_SIZE = 68;
    private static final int ROWS = 5;
    private static final int COLS = 8;
    private static final int HERO_SIZE = 56;

    private GameEngine gameEngine;
    private InputHandler inputHandler;

    private BufferedImage archerSprite;
    private List<Archer> archers = new ArrayList<>();
    private List<Projectile> projectiles = new ArrayList<>();
    private boolean[][] occupied = new boolean[ROWS][COLS];

    private boolean placingArcher = true;

    public GamePanel() {
        this.setPreferredSize(new Dimension(SCREEN_WIDTH, SCREEN_HEIGHT));
        this.setBackground(Color.BLACK);
        this.setDoubleBuffered(true);

        this.archerSprite = loadArcherSprite();

        inputHandler = new InputHandler();

        this.addMouseListener(inputHandler);
        this.addKeyListener(inputHandler);
        this.setFocusable(true);

        setupPlacementControls();

        gameEngine = new GameEngine(this);
    }

    private void setupPlacementControls() {
        this.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (inputHandler.isPaused) {
                    return;
                }

                if (e.getButton() == MouseEvent.BUTTON3) {
                    placingArcher = false;
                    return;
                }

                if (e.getButton() == MouseEvent.BUTTON1 && placingArcher) {
                    int col = (e.getX() - GRID_START_X) / CELL_SIZE;
                    int row = (e.getY() - GRID_START_Y) / CELL_SIZE;

                    if (isValidCell(row, col) && !occupied[row][col]) {
                        int spawnX = GRID_START_X + col * CELL_SIZE + (CELL_SIZE - HERO_SIZE) / 2;
                        int spawnY = GRID_START_Y + row * CELL_SIZE + (CELL_SIZE - HERO_SIZE) / 2;

                        archers.add(new Archer(spawnX, spawnY, archerSprite));
                        occupied[row][col] = true;
                        placingArcher = false;
                    }
                }
            }
        });

        this.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_1) {
                    placingArcher = !placingArcher;
                }
            }
        });
    }

    private boolean isValidCell(int row, int col) {
        return row >= 0 && row < ROWS && col >= 0 && col < COLS;
    }

    public void startGame() {
        gameEngine.start();
    }

    private BufferedImage loadArcherSprite() {
        try {
            InputStream is = getClass().getClassLoader().getResourceAsStream("res/archer.png");
            if (is != null) {
                return ImageIO.read(is);
            }

            File f = new File("src/res/archer.png");
            if (f.exists()) {
                return ImageIO.read(f);
            }

            return null;
        } catch (Exception e) {
            return null;
        }
    }

    public void updateLogic() {
        if (inputHandler.isPaused) {
            return;
        }

        for (Archer archer : archers) {
            archer.update(projectiles);
        }

        Iterator<Projectile> it = projectiles.iterator();
        while (it.hasNext()) {
            Projectile p = it.next();
            p.move();
            if (!p.isActive() || p.getX() > SCREEN_WIDTH) {
                it.remove();
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        drawGrid(g);
        drawPlacementPreview(g);

        for (Archer archer : archers) {
            archer.draw(g);
        }

        for (Projectile p : projectiles) {
            if (p.isActive()) {
                p.draw(g);
            }
        }

        if (inputHandler.isPaused) {
            g.setColor(new Color(255, 182, 193, 150));
            g.fillRect(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);

            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.BOLD, 40));
            g.drawString("GAME PAUSED", 260, 300);
        }
    }

    private void drawGrid(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;

        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                int x = GRID_START_X + col * CELL_SIZE;
                int y = GRID_START_Y + row * CELL_SIZE;

                if ((row + col) % 2 == 0) {
                    g2d.setColor(new Color(28, 36, 28));
                } else {
                    g2d.setColor(new Color(34, 44, 34));
                }
                g2d.fillRect(x, y, CELL_SIZE, CELL_SIZE);

                g2d.setColor(new Color(90, 120, 90));
                g2d.drawRect(x, y, CELL_SIZE, CELL_SIZE);
            }
        }
    }

    private void drawPlacementPreview(Graphics g) {
        if (!placingArcher || inputHandler.isPaused) {
            return;
        }

        Point mousePos = getMousePosition();
        if (mousePos == null) {
            return;
        }

        int col = (mousePos.x - GRID_START_X) / CELL_SIZE;
        int row = (mousePos.y - GRID_START_Y) / CELL_SIZE;

        if (!isValidCell(row, col)) {
            return;
        }

        int cellX = GRID_START_X + col * CELL_SIZE;
        int cellY = GRID_START_Y + row * CELL_SIZE;
        boolean canPlace = !occupied[row][col];

        Graphics2D g2d = (Graphics2D) g.create();

        g2d.setColor(canPlace ? new Color(80, 220, 120, 75) : new Color(230, 70, 70, 85));
        g2d.fillRect(cellX + 1, cellY + 1, CELL_SIZE - 1, CELL_SIZE - 1);

        if (archerSprite != null) {
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55f));
            double aspectRatio = (double) archerSprite.getHeight() / archerSprite.getWidth();
            int drawWidth = HERO_SIZE;
            int drawHeight = (int) Math.round(drawWidth * aspectRatio);

            if (drawHeight > HERO_SIZE + 16) {
                drawHeight = HERO_SIZE + 16;
                drawWidth = (int) Math.round(drawHeight / aspectRatio);
            }

            int drawX = cellX + (CELL_SIZE - drawWidth) / 2;
            int drawY = cellY + (CELL_SIZE + HERO_SIZE) / 2 - drawHeight;
            g2d.drawImage(archerSprite, drawX, drawY, drawWidth, drawHeight, null);
        }

        g2d.dispose();
    }

    public InputHandler getInputHandler() {
        return inputHandler;
    }
}