package core;

import entities.heroes.LeadKnight;
import entities.heroes.Archer;
import entities.heroes.Warrior;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import javax.swing.*;
import managers.GameState;
import managers.GameWorld;
import managers.GridManager;
import rendering.HeroRenderer;

/** Playable hero integration scene, independent of the unfinished campaign. */
public class GamePanel extends JPanel {
    public static final int SCREEN_WIDTH = 800, SCREEN_HEIGHT = 600;
    private static final Color BACKGROUND = new Color(15, 23, 33);
    private static final Color TEXT = new Color(230, 236, 233), MUTED = new Color(145, 165, 167);
    private static final Color GOLD = new Color(246, 204, 115), MINT = new Color(111, 219, 175);
    private static final Rectangle WARRIOR = new Rectangle(40, 539, 155, 35);
    private static final Rectangle ARCHER = new Rectangle(204, 539, 155, 35);
    private static final Rectangle UPGRADE = new Rectangle(368, 539, 179, 35);
    private static final Rectangle PAUSE = new Rectangle(556, 539, 96, 35);
    private static final Rectangle RESTART = new Rectangle(661, 539, 99, 35);
    private enum Placement { NONE, WARRIOR, ARCHER }
    private final GameWorld world = new GameWorld();
    private final GameEngine gameEngine;
    private final InputHandler inputHandler;
    private Placement placement = Placement.NONE;
    private Point pointer, moveMarker;

    public GamePanel() {
        setPreferredSize(new Dimension(SCREEN_WIDTH, SCREEN_HEIGHT));
        setBackground(BACKGROUND); setDoubleBuffered(true); setFocusable(true);
        inputHandler = new InputHandler(this);
        addMouseListener(inputHandler); addMouseMotionListener(inputHandler);
        gameEngine = new GameEngine(this);
        for (int key : new int[] {KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_U,
                KeyEvent.VK_ESCAPE, KeyEvent.VK_SPACE, KeyEvent.VK_R}) {
            final int code = key;
            String action = "command-" + key;
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key, 0, true), action);
            getActionMap().put(action, new AbstractAction() {
                @Override public void actionPerformed(ActionEvent event) { handleKeyCode(code); }
            });
        }
    }

    public void startGame() { gameEngine.start(); requestFocusInWindow(); }
    public void stopGame() { gameEngine.stop(); }
    public GameWorld getWorld() { return world; }
    public InputHandler getInputHandler() { return inputHandler; }
    public void updateLogic() {
        world.update();
        inputHandler.isPaused = world.getState() == GameState.PAUSED;
        if (world.getState() == GameState.GAME_OVER || world.getState() == GameState.VICTORY) {
            placement = Placement.NONE; moveMarker = null;
            updateCursor();
        }
    }

    public void handleMouseMoved(Point point) { pointer = point; updateCursor(); repaint(); }
    public void handleMousePressed(MouseEvent event) {
        requestFocusInWindow();
        Point p = event.getPoint(); pointer = p;
        if (SwingUtilities.isRightMouseButton(event)) {
            if (placement != Placement.NONE) placement = Placement.NONE;
            else if (world.getState() == GameState.PLAYING && GameWorld.PLAY_AREA.contains(p)) {
                inputHandler.targetX = p.x; inputHandler.targetY = p.y;
                world.moveLeadTo(p.x, p.y); moveMarker = p;
            }
        } else if (SwingUtilities.isLeftMouseButton(event)) {
            inputHandler.clickX = p.x; inputHandler.clickY = p.y;
            if (WARRIOR.contains(p)) selectPlacement(Placement.WARRIOR);
            else if (ARCHER.contains(p)) selectPlacement(Placement.ARCHER);
            else if (UPGRADE.contains(p)) world.upgradeLead();
            else if (PAUSE.contains(p)) togglePause();
            else if (RESTART.contains(p)) restart();
            else if (world.getState() == GameState.PLAYING && placement != Placement.NONE) {
                int row = world.getGrid().getRowFromY(p.y), col = world.getGrid().getColFromX(p.x);
                boolean placed = placement == Placement.WARRIOR
                        ? world.placeWarrior(row, col) : world.placeArcher(row, col);
                if (placed) placement = Placement.NONE;
            }
        }
        updateCursor(); repaint();
    }

    public void handleKeyPressed(KeyEvent event) { handleKeyCode(event.getKeyCode()); }
    private void handleKeyCode(int code) {
        switch (code) {
            case KeyEvent.VK_1 -> selectPlacement(Placement.WARRIOR);
            case KeyEvent.VK_2 -> selectPlacement(Placement.ARCHER);
            case KeyEvent.VK_U -> world.upgradeLead();
            case KeyEvent.VK_ESCAPE, KeyEvent.VK_SPACE -> togglePause();
            case KeyEvent.VK_R -> restart();
            default -> { }
        }
        updateCursor(); repaint();
    }
    private void selectPlacement(Placement next) {
        if (world.getState() == GameState.PLAYING) placement = placement == next ? Placement.NONE : next;
    }
    private void updateCursor() {
        setCursor(Cursor.getPredefinedCursor(placement == Placement.NONE ? Cursor.DEFAULT_CURSOR : Cursor.CROSSHAIR_CURSOR));
    }
    private void togglePause() {
        world.togglePause(); inputHandler.isPaused = world.getState() == GameState.PAUSED;
    }
    private void restart() {
        world.restart(); placement = Placement.NONE; moveMarker = null;
        inputHandler.isPaused = false; inputHandler.clickX = inputHandler.clickY = -1;
        inputHandler.targetX = world.getLeadKnight().getX() + world.getLeadKnight().getWidth() / 2;
        inputHandler.targetY = world.getLeadKnight().getY() + world.getLeadKnight().getHeight() / 2;
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            drawHeader(g); drawBoard(g); drawMoveMarker(g); drawPlacement(g);
            world.getEntities().draw(g); drawActions(g);
            if (world.getState() != GameState.PLAYING) drawOverlay(g);
        } finally { g.dispose(); }
    }

    private void drawHeader(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(27, 41, 48), 800, 120, BACKGROUND));
        g.fillRect(0, 0, 800, 112);
        text(g, "KINGDOM OF LIGHT  /  HERO TRAINING", 40, 27, 10, true, MINT);
        g.setFont(new Font("Georgia", Font.BOLD, 29)); g.setColor(TEXT);
        g.drawString("The knight's trial", 39, 61);
        text(g, "Right-click to move  /  Melee attacks are automatic", 40, 84, 11, false, MUTED);
        text(g, "Defend the left edge. Recruit allies. Survive three waves.", 40, 101, 11, false, MUTED);
        LeadKnight hero = world.getLeadKnight();
        HeroRenderer.drawTierIcon(g, hero.getLevel(), 425, 28, 58);
        text(g, "KNIGHT  /  TIER " + hero.getLevel(), 491, 37, 12, true, GOLD);
        text(g, hero.getHp() + " / " + hero.getMaxHp() + " HP", 491, 58, 11, false, TEXT);
        g.setColor(new Color(43, 58, 64)); g.fillRoundRect(491, 68, 132, 5, 5, 5);
        g.setColor(MINT); g.fillRoundRect(491, 68, (int) (132.0 * hero.getHp() / hero.getMaxHp()), 5, 5, 5);
        text(g, "DMG " + hero.getDamage() + "   /   "
                + String.format(java.util.Locale.ROOT, "%.2fs", hero.getCooldown() / 60.0), 491, 92, 10, false, MUTED);
        g.setColor(new Color(37, 47, 50)); g.fillRoundRect(656, 20, 104, 45, 12, 12);
        g.setColor(GOLD); g.fillOval(668, 34, 16, 16);
        g.setColor(new Color(134, 96, 40)); g.drawOval(672, 37, 8, 10);
        text(g, Integer.toString(world.getGold()), 696, 51, 21, true, GOLD);
        text(g, "WAVE " + world.getWave() + " / 3", 658, 86, 11, false, TEXT);
        text(g, world.getKills() + " defeated", 658, 102, 11, false, MUTED);
    }

    private void drawBoard(Graphics2D g) {
        g.setColor(new Color(35, 49, 49)); g.fillRoundRect(33, 113, 734, 414, 12, 12);
        for (int row = 0; row < GridManager.ROWS; row++) for (int col = 0; col < GridManager.COLS; col++) {
            int x = world.getGrid().getPixelX(col), y = world.getGrid().getPixelY(row);
            g.setColor((row + col) % 2 == 0 ? new Color(37, 58, 47) : new Color(41, 62, 50));
            g.fillRect(x, y, GridManager.CELL_SIZE, GridManager.CELL_SIZE);
            g.setColor(new Color(92, 118, 81, 36)); g.drawRect(x, y, GridManager.CELL_SIZE, GridManager.CELL_SIZE);
            for (int tuft = 0; tuft < 3; tuft++) {
                int gx = x + 13 + Math.floorMod(row * 37 + col * 23 + tuft * 19, 57);
                int gy = y + 14 + Math.floorMod(row * 19 + col * 31 + tuft * 17, 57);
                g.setColor(new Color(102, 135, 86, 45));
                g.drawLine(gx, gy, gx - 2, gy - 4); g.drawLine(gx, gy, gx + 2, gy - 3);
            }
        }
        g.setPaint(new GradientPaint(40, 120, new Color(103, 191, 150, 75), 63, 120, new Color(103, 191, 150, 0)));
        g.fillRect(40, 120, 23, 400);
        g.setPaint(new GradientPaint(738, 120, new Color(176, 78, 70, 0), 760, 120, new Color(176, 78, 70, 65)));
        g.fillRect(738, 120, 22, 400);
        g.setColor(new Color(112, 182, 144, 150)); g.setStroke(new BasicStroke(2)); g.drawLine(40, 121, 40, 519);
        for (int row = 0; row < 5; row++) text(g, Integer.toString(row + 1), 19, 164 + row * 80, 9, false, MUTED);
    }

    private void drawMoveMarker(Graphics2D g) {
        if (moveMarker == null || !world.getLeadKnight().isMoving()) return;
        g.setColor(new Color(246, 204, 115, 180)); g.setStroke(new BasicStroke(1.2f));
        g.drawOval(moveMarker.x - 8, moveMarker.y - 4, 16, 8);
        g.drawLine(moveMarker.x - 11, moveMarker.y, moveMarker.x - 5, moveMarker.y);
        g.drawLine(moveMarker.x + 5, moveMarker.y, moveMarker.x + 11, moveMarker.y);
    }

    private void drawPlacement(Graphics2D g) {
        if (placement == Placement.NONE || pointer == null || world.getState() != GameState.PLAYING) return;
        int row = world.getGrid().getRowFromY(pointer.y), col = world.getGrid().getColFromX(pointer.x);
        if (row < 0 || col < 0) return;
        boolean valid = world.getGrid().canPlaceHero(row, col)
                && world.getGold() >= (placement == Placement.WARRIOR ? Warrior.PRICE : Archer.PRICE);
        int x = world.getGrid().getPixelX(col), y = world.getGrid().getPixelY(row);
        g.setColor(valid ? new Color(111, 219, 175, 50) : new Color(235, 112, 104, 65)); g.fillRect(x + 1, y + 1, 78, 78);
        g.setColor(valid ? MINT : new Color(235, 112, 104)); g.setStroke(new BasicStroke(2)); g.drawRect(x + 3, y + 3, 74, 74);
        if (placement == Placement.WARRIOR) {
            Composite before = g.getComposite(); g.setComposite(AlphaComposite.SrcOver.derive(.5f));
            HeroRenderer.drawTierIcon(g, 1, x + 9, y + 5, 62); g.setComposite(before);
        } else text(g, "ARCHER", x + 18, y + 44, 10, true, valid ? MINT : GOLD);
    }

    private void drawActions(Graphics2D g) {
        String price = world.getLeadKnight().isDead() ? "--"
                : world.getLeadKnight().canUpgrade() ? world.getLeadKnight().nextUpgradeCost() + "g" : "MAX";
        button(g, WARRIOR, "[1] Warrior  " + Warrior.PRICE + "g", placement == Placement.WARRIOR, false);
        button(g, ARCHER, "[2] Archer  " + Archer.PRICE + "g", placement == Placement.ARCHER, false);
        button(g, UPGRADE, "[U] Upgrade  " + price, false, true);
        button(g, PAUSE, world.getState() == GameState.PAUSED ? "Resume" : "[Esc] Pause", false, false);
        button(g, RESTART, "[R] Restart", false, false);
        String notice = placement == Placement.NONE ? world.getNotice()
                : "Choose a cell for " + placement.name().toLowerCase(java.util.Locale.ROOT) + ". Right-click to cancel.";
        g.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        if (notice == null) notice = "";
        while (notice.length() > 0 && g.getFontMetrics().stringWidth(notice) > 720) notice = notice.substring(0, notice.length() - 1);
        text(g, notice, 40, 591, 10, false, MUTED);
    }

    private void button(Graphics2D g, Rectangle box, String label, boolean selected, boolean accent) {
        boolean hover = pointer != null && box.contains(pointer);
        g.setColor(selected ? new Color(45, 84, 68) : accent ? new Color(65, 55, 37)
                : hover ? new Color(43, 58, 65) : new Color(30, 44, 51));
        g.fillRoundRect(box.x, box.y, box.width, box.height, 8, 8);
        g.setColor(selected ? MINT : accent ? new Color(143, 115, 62) : new Color(65, 83, 87));
        g.setStroke(new BasicStroke(1)); g.drawRoundRect(box.x, box.y, box.width, box.height, 8, 8);
        g.setFont(new Font("Segoe UI", Font.BOLD, 11));
        text(g, label, box.x + (box.width - g.getFontMetrics().stringWidth(label)) / 2, box.y + 22, 11, true, accent ? GOLD : TEXT);
    }

    private void drawOverlay(Graphics2D g) {
        GameState s = world.getState();
        if (s != GameState.PAUSED && s != GameState.GAME_OVER && s != GameState.VICTORY) return;
        g.setColor(new Color(8, 16, 22, 185)); g.fillRect(40, 120, 720, 400);
        g.setColor(new Color(22, 34, 42, 245)); g.fillRoundRect(205, 239, 390, 148, 16, 16);
        g.setColor(s == GameState.VICTORY ? MINT : GOLD); g.setFont(new Font("Georgia", Font.BOLD, 31));
        centered(g, s == GameState.PAUSED ? "A moment of rest" : s == GameState.VICTORY ? "The line holds" : "The line has fallen", 292);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 12)); g.setColor(TEXT);
        centered(g, s == GameState.PAUSED ? "Press Escape or Space to return to battle." : "Press R to begin a new training encounter.", 325);
        g.setColor(MUTED); g.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        centered(g, s == GameState.PAUSED ? "All movement and combat are paused."
                : world.getKills() + " enemies defeated  /  Knight tier " + world.getLeadKnight().getLevel(), 352);
    }
    private static void centered(Graphics2D g, String text, int y) { g.drawString(text, (800 - g.getFontMetrics().stringWidth(text)) / 2, y); }
    private static void text(Graphics2D g, String text, int x, int y, int size, boolean bold, Color color) {
        g.setFont(new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size)); g.setColor(color); g.drawString(text, x, y);
    }
}
