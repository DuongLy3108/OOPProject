package core;

import entities.heroes.Archer;
import entities.heroes.LeadKnight;
import entities.heroes.Mage;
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

/** Playable PvZ-inspired hero defense scene with drag-and-drop cards and cell-snapped Prince movement. */
public class GamePanel extends JPanel {
    public static final int SCREEN_WIDTH = 800, SCREEN_HEIGHT = 600;
    private static final Color WOOD_DARK = new Color(46, 33, 24);
    private static final Color WOOD_MID = new Color(74, 53, 38);
    private static final Color WOOD_BORDER = new Color(115, 84, 55);
    private static final Color TEXT = new Color(245, 238, 222);
    private static final Color MUTED = new Color(196, 184, 162);
    private static final Color GOLD = new Color(246, 204, 96);
    private static final Color MINT = new Color(102, 224, 152);
    private static final Color DANGER = new Color(235, 102, 96);

    // Top Seed Bank card & control bounds
    private static final Rectangle WARRIOR_CARD = new Rectangle(108, 16, 98, 80);
    private static final Rectangle ARCHER_CARD = new Rectangle(212, 16, 98, 80);
    private static final Rectangle MAGE_CARD = new Rectangle(316, 16, 98, 80);
    private static final Rectangle UPGRADE_BTN = new Rectangle(495, 71, 146, 26);
    private static final Rectangle PAUSE_BTN = new Rectangle(658, 68, 60, 28);
    private static final Rectangle RESTART_BTN = new Rectangle(724, 68, 62, 28);

    private enum Placement { NONE, WARRIOR, ARCHER, MAGE }

    private final GameWorld world = new GameWorld();
    private final GameEngine gameEngine;
    private final InputHandler inputHandler;

    private Placement placement = Placement.NONE;
    private boolean dragPending;
    private boolean draggingCard;
    private boolean wasSelectedBeforePress;
    private Point pressPoint;
    private Point pointer;

    public GamePanel() {
        setPreferredSize(new Dimension(SCREEN_WIDTH, SCREEN_HEIGHT));
        setBackground(WOOD_DARK);
        setDoubleBuffered(true);
        setFocusable(true);
        inputHandler = new InputHandler(this);
        addMouseListener(inputHandler);
        addMouseMotionListener(inputHandler);
        gameEngine = new GameEngine(this);
        for (int key : new int[] {
                KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3, KeyEvent.VK_U,
                KeyEvent.VK_ESCAPE, KeyEvent.VK_SPACE, KeyEvent.VK_R,
                KeyEvent.VK_W, KeyEvent.VK_A, KeyEvent.VK_S, KeyEvent.VK_D,
                KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT
        }) {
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
            clearPlacement();
            updateCursor();
        }
    }

    public void handleMouseMoved(Point point) {
        pointer = point;
        updateCursor();
        repaint();
    }

    public void handleMouseDragged(MouseEvent event) {
        Point p = event.getPoint();
        pointer = p;
        if (dragPending && pressPoint != null && p.distance(pressPoint) > 6.0) {
            draggingCard = true;
        }
        updateCursor();
        repaint();
    }

    public void handleMousePressed(MouseEvent event) {
        requestFocusInWindow();
        Point p = event.getPoint();
        pointer = p;
        if (SwingUtilities.isRightMouseButton(event)) {
            if (placement != Placement.NONE) {
                clearPlacement();
            } else if (world.getState() == GameState.PLAYING && GameWorld.PLAY_AREA.contains(p)) {
                world.moveLeadTo(p.x, p.y);
                inputHandler.targetX = world.getLeadKnight().getTargetCenterX();
                inputHandler.targetY = world.getLeadKnight().getTargetCenterY();
            }
        } else if (SwingUtilities.isLeftMouseButton(event)) {
            inputHandler.clickX = p.x;
            inputHandler.clickY = p.y;
            Placement card = cardAt(p);
            if (card != Placement.NONE) {
                if (world.getState() == GameState.PLAYING) {
                    wasSelectedBeforePress = (placement == card);
                    placement = card;
                    dragPending = true;
                    draggingCard = false;
                    pressPoint = p;
                }
            } else if (UPGRADE_BTN.contains(p)) {
                world.upgradeLead();
            } else if (PAUSE_BTN.contains(p)) {
                togglePause();
            } else if (RESTART_BTN.contains(p)) {
                restart();
            } else if (world.getState() == GameState.PLAYING && placement != Placement.NONE) {
                if (tryPlaceAtPoint(p)) {
                    clearPlacement();
                }
            }
        }
        updateCursor();
        repaint();
    }

    public void handleMouseReleased(MouseEvent event) {
        if (!SwingUtilities.isLeftMouseButton(event)) { return; }
        Point p = event.getPoint();
        pointer = p;
        if (dragPending) {
            if (draggingCard) {
                if (world.getState() == GameState.PLAYING && placement != Placement.NONE) {
                    tryPlaceAtPoint(p);
                }
                clearPlacement();
            } else {
                // Quick click on a card toggles selection on/off for click-to-place mode
                if (wasSelectedBeforePress && cardAt(p) == placement) {
                    clearPlacement();
                }
                dragPending = false;
                pressPoint = null;
            }
            updateCursor();
            repaint();
        }
    }

    public void handleKeyPressed(KeyEvent event) { handleKeyCode(event.getKeyCode()); }

    private void handleKeyCode(int code) {
        switch (code) {
            case KeyEvent.VK_1 -> selectPlacement(Placement.WARRIOR);
            case KeyEvent.VK_2 -> selectPlacement(Placement.ARCHER);
            case KeyEvent.VK_3 -> selectPlacement(Placement.MAGE);
            case KeyEvent.VK_U -> world.upgradeLead();
            case KeyEvent.VK_ESCAPE, KeyEvent.VK_SPACE -> togglePause();
            case KeyEvent.VK_R -> restart();
            case KeyEvent.VK_W, KeyEvent.VK_UP -> stepPrince(-1, 0);
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> stepPrince(1, 0);
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> stepPrince(0, -1);
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> stepPrince(0, 1);
            default -> { }
        }
        updateCursor();
        repaint();
    }

    private void stepPrince(int dRow, int dCol) {
        if (world.getState() != GameState.PLAYING) { return; }
        world.moveLeadByCell(dRow, dCol);
        inputHandler.targetX = world.getLeadKnight().getTargetCenterX();
        inputHandler.targetY = world.getLeadKnight().getTargetCenterY();
    }

    private boolean tryPlaceAtPoint(Point p) {
        int row = world.getGrid().getRowFromY(p.y);
        int col = world.getGrid().getColFromX(p.x);
        if (row < 0 || col < 0) { return false; }
        return switch (placement) {
            case WARRIOR -> world.placeWarrior(row, col);
            case ARCHER -> world.placeArcher(row, col);
            case MAGE -> world.placeMage(row, col);
            case NONE -> false;
        };
    }

    private Placement cardAt(Point p) {
        if (WARRIOR_CARD.contains(p)) return Placement.WARRIOR;
        if (ARCHER_CARD.contains(p)) return Placement.ARCHER;
        if (MAGE_CARD.contains(p)) return Placement.MAGE;
        return Placement.NONE;
    }

    private void selectPlacement(Placement next) {
        if (world.getState() == GameState.PLAYING) {
            placement = (placement == next) ? Placement.NONE : next;
            dragPending = false;
            draggingCard = false;
        }
    }

    private void clearPlacement() {
        placement = Placement.NONE;
        dragPending = false;
        draggingCard = false;
        pressPoint = null;
    }

    private void updateCursor() {
        if (draggingCard) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        } else if (placement != Placement.NONE) {
            setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
        } else {
            setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
        }
    }

    private void togglePause() {
        world.togglePause();
        inputHandler.isPaused = world.getState() == GameState.PAUSED;
    }

    private void restart() {
        world.restart();
        clearPlacement();
        inputHandler.isPaused = false;
        inputHandler.clickX = inputHandler.clickY = -1;
        inputHandler.targetX = world.getLeadKnight().getTargetCenterX();
        inputHandler.targetY = world.getLeadKnight().getTargetCenterY();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            drawTopSeedBank(g);
            drawBattlefield(g);
            drawPrinceTargetCell(g);
            drawPlacementPreview(g);
            world.getEntities().draw(g);
            drawDraggedCardGhost(g);
            drawBottomBar(g);
            if (world.getState() != GameState.PLAYING) {
                drawOverlay(g);
            }
        } finally {
            g.dispose();
        }
    }

    private void drawTopSeedBank(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(58, 41, 29), 0, 112, WOOD_DARK));
        g.fillRect(0, 0, SCREEN_WIDTH, 112);

        // Wooden Seed Bank Tray (Gold + Unit Cards)
        g.setColor(WOOD_MID);
        g.fillRoundRect(14, 8, 408, 96, 12, 12);
        g.setColor(WOOD_BORDER);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(14, 8, 408, 96, 12, 12);

        // Sun / Gold counter slot
        g.setColor(new Color(42, 30, 22));
        g.fillRoundRect(22, 16, 78, 80, 10, 10);
        g.setColor(new Color(143, 108, 60));
        g.setStroke(new BasicStroke(1.2f));
        g.drawRoundRect(22, 16, 78, 80, 10, 10);
        // Sun-gold emblem
        g.setColor(new Color(248, 206, 82));
        g.fillOval(45, 23, 32, 32);
        g.setColor(new Color(179, 128, 30));
        g.setStroke(new BasicStroke(2f));
        g.drawOval(49, 27, 24, 24);
        String goldText = Integer.toString(world.getGold());
        g.setFont(new Font("Segoe UI", Font.BOLD, 20));
        g.setColor(GOLD);
        g.drawString(goldText, 22 + (78 - g.getFontMetrics().stringWidth(goldText)) / 2, 77);
        text(g, "GOLD", 46, 91, 9, true, MUTED);

        // Seed Cards
        drawSeedCard(g, WARRIOR_CARD, "WARRIOR", "Warrior", Warrior.PRICE, "1", placement == Placement.WARRIOR);
        drawSeedCard(g, ARCHER_CARD, "ARCHER", "Archer", Archer.PRICE, "2", placement == Placement.ARCHER);
        drawSeedCard(g, MAGE_CARD, "MAGE", "Mage", Mage.PRICE, "3", placement == Placement.MAGE);

        // Prince Status & Upgrade Panel
        g.setColor(WOOD_MID);
        g.fillRoundRect(430, 8, 220, 96, 12, 12);
        g.setColor(WOOD_BORDER);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(430, 8, 220, 96, 12, 12);

        LeadKnight prince = world.getLeadKnight();
        g.setColor(new Color(42, 30, 22));
        g.fillRoundRect(437, 15, 52, 82, 8, 8);
        HeroRenderer.drawTierIcon(g, prince.getLevel(), 439, 26, 48);
        text(g, "PRINCE  T" + prince.getLevel(), 495, 26, 11, true, GOLD);
        text(g, prince.getHp() + " / " + prince.getMaxHp() + " HP", 495, 41, 10, false, TEXT);
        g.setColor(new Color(32, 24, 18));
        g.fillRoundRect(495, 46, 146, 6, 4, 4);
        g.setColor(MINT);
        int hpW = (int) Math.round(146.0 * prince.getHp() / prince.getMaxHp());
        g.fillRoundRect(495, 46, hpW, 6, 4, 4);
        text(g, "DMG " + prince.getDamage() + "  /  "
                + String.format(java.util.Locale.ROOT, "%.2fs", prince.getCooldown() / 60.0), 495, 64, 10, false, MUTED);

        String upgCost = prince.isDead() ? "--" : prince.canUpgrade() ? prince.nextUpgradeCost() + "g" : "MAX";
        boolean canBuyUpg = world.getState() == GameState.PLAYING && prince.canUpgrade()
                && world.getGold() >= prince.nextUpgradeCost();
        drawButton(g, UPGRADE_BTN, "[U] Upgrade  " + upgCost, false, true, canBuyUpg);

        // Wave & Game Controls Panel
        g.setColor(WOOD_MID);
        g.fillRoundRect(654, 8, 134, 96, 12, 12);
        g.setColor(WOOD_BORDER);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(654, 8, 134, 96, 12, 12);
        text(g, "WAVE " + world.getWave() + " / " + GameWorld.TOTAL_WAVES, 663, 26, 11, true, TEXT);
        text(g, world.getKills() + " defeated", 663, 41, 10, false, MUTED);

        // Mini PvZ Wave progress bar with flag
        g.setColor(new Color(34, 26, 20));
        g.fillRoundRect(663, 49, 114, 10, 6, 6);
        int[] waveSizes = {3, 4, 5};
        int totalMonsters = 12;
        int finishedBeforeWave = 0;
        for (int i = 0; i < world.getWave() - 1; i++) finishedBeforeWave += waveSizes[i];
        int progressCount = Math.min(totalMonsters, finishedBeforeWave + world.getSpawnedInWave());
        int progW = (int) Math.round(114.0 * progressCount / totalMonsters);
        g.setColor(new Color(102, 212, 122));
        g.fillRoundRect(663, 49, progW, 10, 6, 6);
        // Little flag at right end
        g.setColor(DANGER);
        g.fillPolygon(new int[] {773, 773, 765}, new int[] {45, 53, 49}, 3);
        g.setColor(TEXT);
        g.drawLine(773, 45, 773, 59);

        drawButton(g, PAUSE_BTN, world.getState() == GameState.PAUSED ? "Play" : "Pause", false, false, true);
        drawButton(g, RESTART_BTN, "Restart", false, false, true);
    }

    private void drawSeedCard(Graphics2D g, Rectangle box, String type, String title,
                              int cost, String hotkey, boolean selected) {
        boolean affordable = world.getGold() >= cost && world.getState() == GameState.PLAYING;
        boolean hover = pointer != null && box.contains(pointer);

        g.setColor(selected ? new Color(252, 245, 215)
                : affordable ? (hover ? new Color(248, 240, 216) : new Color(235, 224, 194))
                : new Color(138, 128, 112));
        g.fillRoundRect(box.x, box.y, box.width, box.height, 9, 9);

        g.setColor(selected ? MINT : hover && affordable ? GOLD : new Color(115, 89, 54));
        g.setStroke(new BasicStroke(selected ? 2.6f : 1.6f));
        g.drawRoundRect(box.x, box.y, box.width, box.height, 9, 9);

        // Hotkey pill
        g.setColor(new Color(62, 46, 33, 210));
        g.fillRoundRect(box.x + 5, box.y + 5, 17, 15, 5, 5);
        text(g, hotkey, box.x + 10, box.y + 16, 9, true, GOLD);

        // Sprite portrait
        HeroRenderer.drawCardPortrait(g, type, box.x + 25, box.y + 7, 46);

        // Bottom strip with name & cost
        g.setColor(new Color(52, 38, 28, 220));
        g.fillRoundRect(box.x + 3, box.y + box.height - 22, box.width - 6, 19, 6, 6);
        text(g, title, box.x + 8, box.y + box.height - 8, 10, true, TEXT);
        String costStr = cost + "g";
        g.setFont(new Font("Segoe UI", Font.BOLD, 10));
        g.setColor(affordable ? GOLD : DANGER);
        g.drawString(costStr, box.x + box.width - 8 - g.getFontMetrics().stringWidth(costStr),
                box.y + box.height - 8);
    }

    private void drawBattlefield(Graphics2D g) {
        // Soil / lawn trim around the board
        g.setColor(new Color(84, 62, 40));
        g.fillRect(0, 112, SCREEN_WIDTH, 416);

        // Left Castle Keep / Princess Defense Zone (x = 0..40)
        g.setPaint(new GradientPaint(0, 120, new Color(76, 86, 102), 40, 120, new Color(56, 64, 78)));
        g.fillRect(0, 120, 40, 400);
        g.setColor(new Color(98, 110, 128));
        for (int y = 120; y < 520; y += 20) {
            g.drawLine(0, y, 40, y);
            g.drawLine((y / 20) % 2 == 0 ? 18 : 28, y, (y / 20) % 2 == 0 ? 18 : 28, y + 20);
        }
        // Royal banner stripe
        g.setColor(new Color(204, 158, 66, 190));
        g.fillRect(36, 120, 4, 400);

        // Right Cobblestone Monster Approach (x = 760..800)
        g.setPaint(new GradientPaint(760, 120, new Color(118, 92, 64), 800, 120, new Color(88, 67, 46)));
        g.fillRect(760, 120, 40, 400);
        g.setColor(new Color(74, 55, 38, 120));
        for (int y = 120; y < 520; y += 26) {
            g.drawLine(760, y, 800, y);
        }

        // PvZ 5x9 Alternating Green Turf Lawn
        for (int row = 0; row < GridManager.ROWS; row++) {
            for (int col = 0; col < GridManager.COLS; col++) {
                int x = world.getGrid().getPixelX(col);
                int y = world.getGrid().getPixelY(row);
                boolean light = (row + col) % 2 == 0;
                Color grass = light
                        ? (row % 2 == 0 ? new Color(108, 182, 74) : new Color(100, 174, 68))
                        : (row % 2 == 0 ? new Color(90, 160, 58) : new Color(83, 152, 53));
                g.setColor(grass);
                g.fillRect(x, y, GridManager.CELL_SIZE, GridManager.CELL_SIZE);

                // Subtle PvZ turf border
                g.setColor(new Color(44, 92, 30, 42));
                g.drawRect(x, y, GridManager.CELL_SIZE, GridManager.CELL_SIZE);

                // Grass blade details
                for (int tuft = 0; tuft < 3; tuft++) {
                    int gx = x + 13 + Math.floorMod(row * 37 + col * 23 + tuft * 19, 56);
                    int gy = y + 16 + Math.floorMod(row * 19 + col * 31 + tuft * 17, 54);
                    g.setColor(new Color(52, 114, 34, 85));
                    g.drawLine(gx, gy, gx - 2, gy - 4);
                    g.drawLine(gx, gy, gx + 2, gy - 3);
                }

                if (world.getGrid().isBlocked(row, col)) {
                    g.setColor(new Color(92, 98, 104));
                    g.fillRoundRect(x + 14, y + 20, GridManager.CELL_SIZE - 28, GridManager.CELL_SIZE - 28, 18, 18);
                }
            }
        }

        // Subtle danger tint at right spawn edge & crisp defense line at x=40
        g.setPaint(new GradientPaint(736, 120, new Color(180, 68, 56, 0), 760, 120, new Color(180, 68, 56, 75)));
        g.fillRect(736, 120, 24, 400);
        g.setColor(new Color(246, 204, 115, 190));
        g.setStroke(new BasicStroke(2));
        g.drawLine(40, 120, 40, 520);

        // Lane numbers on stone badges
        for (int row = 0; row < GridManager.ROWS; row++) {
            int badgeY = 152 + row * GridManager.CELL_SIZE;
            g.setColor(new Color(40, 46, 56, 200));
            g.fillRoundRect(10, badgeY, 18, 18, 6, 6);
            text(g, Integer.toString(row + 1), 16, badgeY + 13, 10, true, GOLD);
        }
    }

    private void drawPrinceTargetCell(Graphics2D g) {
        LeadKnight prince = world.getLeadKnight();
        if (prince.isDead()) { return; }

        // Highlight hovered target cell subtly when idle/ready to right-click move
        if (placement == Placement.NONE && pointer != null && GameWorld.PLAY_AREA.contains(pointer)
                && world.getState() == GameState.PLAYING) {
            int hoverRow = world.getGrid().getRowFromY(pointer.y);
            int hoverCol = world.getGrid().getColFromX(pointer.x);
            if (hoverRow >= 0 && hoverCol >= 0) {
                int hx = world.getGrid().getPixelX(hoverCol);
                int hy = world.getGrid().getPixelY(hoverRow);
                g.setColor(new Color(255, 255, 255, 30));
                g.fillRect(hx + 1, hy + 1, GridManager.CELL_SIZE - 2, GridManager.CELL_SIZE - 2);
            }
        }

        if (!prince.isMoving()) { return; }
        int col = world.getGrid().clampColFromX(prince.getTargetCenterX());
        int row = world.getGrid().clampRowFromY(prince.getTargetCenterY());
        int cellX = world.getGrid().getPixelX(col);
        int cellY = world.getGrid().getPixelY(row);
        int cx = world.getGrid().getCellCenterX(col);
        int cy = world.getGrid().getCellCenterY(row);

        g.setColor(new Color(246, 204, 115, 45));
        g.fillRect(cellX + 2, cellY + 2, GridManager.CELL_SIZE - 4, GridManager.CELL_SIZE - 4);
        g.setColor(new Color(246, 204, 115, 210));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                0, new float[] {6, 4}, 0));
        g.drawRect(cellX + 3, cellY + 3, GridManager.CELL_SIZE - 6, GridManager.CELL_SIZE - 6);

        g.setStroke(new BasicStroke(1.5f));
        g.drawOval(cx - 10, cy - 5, 20, 10);
        g.drawLine(cx - 13, cy, cx - 6, cy);
        g.drawLine(cx + 6, cy, cx + 13, cy);
    }

    private void drawPlacementPreview(Graphics2D g) {
        if (placement == Placement.NONE || pointer == null || world.getState() != GameState.PLAYING) { return; }
        int row = world.getGrid().getRowFromY(pointer.y);
        int col = world.getGrid().getColFromX(pointer.x);
        if (row < 0 || col < 0) { return; }
        int cost = placement == Placement.WARRIOR ? Warrior.PRICE
                : placement == Placement.ARCHER ? Archer.PRICE : Mage.PRICE;
        boolean valid = world.getGrid().canPlaceHero(row, col) && world.getGold() >= cost;
        int x = world.getGrid().getPixelX(col);
        int y = world.getGrid().getPixelY(row);

        g.setColor(valid ? new Color(102, 224, 152, 70) : new Color(235, 102, 96, 80));
        g.fillRect(x + 1, y + 1, GridManager.CELL_SIZE - 2, GridManager.CELL_SIZE - 2);
        g.setColor(valid ? MINT : DANGER);
        g.setStroke(new BasicStroke(2.2f));
        g.drawRect(x + 2, y + 2, GridManager.CELL_SIZE - 4, GridManager.CELL_SIZE - 4);
        HeroRenderer.drawPlacementGhost(g, placement.name(), x + 9, y + 8, 62, valid ? 0.65f : 0.35f);
    }

    private void drawDraggedCardGhost(Graphics2D g) {
        if (!draggingCard || placement == Placement.NONE || pointer == null
                || world.getState() != GameState.PLAYING) { return; }
        HeroRenderer.drawPlacementGhost(g, placement.name(), pointer.x - 30, pointer.y - 34, 60, 0.85f);
    }

    private void drawBottomBar(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 528, WOOD_MID, 0, SCREEN_HEIGHT, WOOD_DARK));
        g.fillRect(0, 528, SCREEN_WIDTH, 72);
        g.setColor(WOOD_BORDER);
        g.setStroke(new BasicStroke(2f));
        g.drawLine(0, 529, SCREEN_WIDTH, 529);

        String notice = placement == Placement.NONE ? world.getNotice()
                : (draggingCard ? "Drop on a grass cell to deploy " : "Click a grass cell to deploy ")
                + placement.name().toLowerCase(java.util.Locale.ROOT) + " (Right-click to cancel).";
        if (notice == null) notice = "";
        g.setFont(new Font("Segoe UI", Font.BOLD, 12));
        while (notice.length() > 0 && g.getFontMetrics().stringWidth(notice) > 740) {
            notice = notice.substring(0, notice.length() - 1);
        }
        text(g, notice, 28, 554, 12, true, TEXT);
        text(g, "Drag cards or [1][2][3] Deploy   |   Right-click / WASD Move Prince to Cell   |   [U] Upgrade   |   [Space] Pause   |   [R] Restart",
                28, 579, 10, false, MUTED);
    }

    private void drawButton(Graphics2D g, Rectangle box, String label, boolean selected,
                            boolean accent, boolean enabled) {
        boolean hover = pointer != null && box.contains(pointer);
        Color fill = selected ? new Color(45, 96, 68)
                : accent ? (enabled ? new Color(110, 82, 34) : new Color(56, 44, 34))
                : hover ? new Color(96, 70, 50) : new Color(54, 39, 28);
        g.setColor(fill);
        g.fillRoundRect(box.x, box.y, box.width, box.height, 8, 8);
        g.setColor(selected ? MINT : accent ? (enabled ? GOLD : new Color(102, 86, 64)) : WOOD_BORDER);
        g.setStroke(new BasicStroke(1.3f));
        g.drawRoundRect(box.x, box.y, box.width, box.height, 8, 8);
        g.setFont(new Font("Segoe UI", Font.BOLD, 10));
        Color fg = accent ? (enabled ? GOLD : MUTED) : TEXT;
        text(g, label, box.x + (box.width - g.getFontMetrics().stringWidth(label)) / 2,
                box.y + (box.height + 8) / 2, 10, true, fg);
    }

    private void drawOverlay(Graphics2D g) {
        GameState s = world.getState();
        if (s != GameState.PAUSED && s != GameState.GAME_OVER && s != GameState.VICTORY) return;
        g.setColor(new Color(14, 12, 10, 170));
        g.fillRect(40, 120, 720, 400);
        g.setColor(new Color(44, 32, 24, 246));
        g.fillRoundRect(195, 232, 410, 156, 16, 16);
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(195, 232, 410, 156, 16, 16);

        g.setColor(s == GameState.VICTORY ? MINT : GOLD);
        g.setFont(new Font("Georgia", Font.BOLD, 30));
        centered(g, s == GameState.PAUSED ? "Battle Paused"
                : s == GameState.VICTORY ? "Victory! Lawn Defended" : "Defeat! Keep Breached", 285);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        g.setColor(TEXT);
        centered(g, s == GameState.PAUSED ? "Press Escape or Space to return to battle."
                : "Press R to start a fresh battle.", 322);
        g.setColor(MUTED);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        centered(g, s == GameState.PAUSED ? "All movement and combat are paused."
                : world.getKills() + " monsters defeated  /  Prince tier " + world.getLeadKnight().getLevel(), 352);
    }

    private static void centered(Graphics2D g, String text, int y) {
        g.drawString(text, (SCREEN_WIDTH - g.getFontMetrics().stringWidth(text)) / 2, y);
    }

    private static void text(Graphics2D g, String text, int x, int y, int size, boolean bold, Color color) {
        g.setFont(new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size));
        g.setColor(color);
        g.drawString(text, x, y);
    }
}
