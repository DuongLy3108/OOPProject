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
import managers.CampaignStage;
import managers.GameState;
import managers.GameWorld;
import managers.GridManager;
import rendering.CharacterArt;
import rendering.HeroRenderer;
import rendering.StoryRenderer;

/** Playable PvZ-inspired hero defense scene with drag-and-drop cards, cell-snapped Lead Knight movement, and 3-stage story campaign. */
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

    // Narrative & overlay button bounds
    private static final Rectangle CUTSCENE_NEXT_BTN = new Rectangle(614, 474, 146, 40);
    private static final Rectangle CUTSCENE_SKIP_BTN = new Rectangle(614, 524, 146, 36);
    private static final Rectangle DIALOGUE_NEXT_BTN = new Rectangle(562, 464, 164, 34);
    private static final Rectangle OVERLAY_PRIMARY_BTN = new Rectangle(228, 362, 164, 34);
    private static final Rectangle OVERLAY_SECONDARY_BTN = new Rectangle(408, 362, 164, 34);
    private static final Rectangle OVERLAY_RETRY_BTN = new Rectangle(318, 362, 164, 34);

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
    private int uiAnimTick;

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
                KeyEvent.VK_ESCAPE, KeyEvent.VK_SPACE, KeyEvent.VK_ENTER, KeyEvent.VK_R,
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

    public void startCampaign() {
        world.startCampaign();
        clearPlacement();
        syncInputAfterStateChange();
        repaint();
    }

    public void startGame() { gameEngine.start(); requestFocusInWindow(); }
    public void stopGame() { gameEngine.stop(); }
    public GameWorld getWorld() { return world; }
    public InputHandler getInputHandler() { return inputHandler; }

    public void updateLogic() {
        uiAnimTick++;
        world.update();
        inputHandler.isPaused = world.getState() == GameState.PAUSED;
        if (world.getState() != GameState.PLAYING) {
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

        if (world.getState() == GameState.CUTSCENE) {
            if (SwingUtilities.isLeftMouseButton(event)) {
                if (CUTSCENE_SKIP_BTN.contains(p)) {
                    world.skipCutscene();
                } else {
                    world.advanceCutscene();
                }
                syncInputAfterStateChange();
            }
            updateCursor();
            repaint();
            return;
        }

        if (world.getState() == GameState.DIALOGUE) {
            if (SwingUtilities.isLeftMouseButton(event)) {
                world.advanceDialogue();
                syncInputAfterStateChange();
            }
            updateCursor();
            repaint();
            return;
        }

        if ((world.getState() == GameState.VICTORY || world.getState() == GameState.GAME_OVER)
                && world.isCampaignMode() && SwingUtilities.isLeftMouseButton(event)) {
            if (world.getState() == GameState.VICTORY) {
                if (OVERLAY_PRIMARY_BTN.contains(p)) {
                    startCampaign();
                    return;
                } else if (OVERLAY_SECONDARY_BTN.contains(p)) {
                    restart();
                    return;
                }
            } else if (OVERLAY_RETRY_BTN.contains(p)) {
                restart();
                return;
            }
        }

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
        if (world.getState() == GameState.CUTSCENE) {
            if (code == KeyEvent.VK_SPACE || code == KeyEvent.VK_ENTER) {
                world.advanceCutscene();
                syncInputAfterStateChange();
            } else if (code == KeyEvent.VK_ESCAPE) {
                world.skipCutscene();
                syncInputAfterStateChange();
            }
            updateCursor();
            repaint();
            return;
        }
        if (world.getState() == GameState.DIALOGUE) {
            if (code == KeyEvent.VK_SPACE || code == KeyEvent.VK_ENTER) {
                world.advanceDialogue();
                syncInputAfterStateChange();
            } else if (code == KeyEvent.VK_R) {
                restart();
            }
            updateCursor();
            repaint();
            return;
        }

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
        syncInputAfterStateChange();
    }

    private void syncInputAfterStateChange() {
        inputHandler.isPaused = world.getState() == GameState.PAUSED;
        inputHandler.clickX = inputHandler.clickY = -1;
        if (world.getLeadKnight() != null) {
            inputHandler.targetX = world.getLeadKnight().getTargetCenterX();
            inputHandler.targetY = world.getLeadKnight().getTargetCenterY();
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (world.getState() == GameState.CUTSCENE) {
                StoryRenderer.drawComicCutscene(g, world.getCutscenePanel(), uiAnimTick,
                        CUTSCENE_NEXT_BTN, CUTSCENE_SKIP_BTN, pointer);
                return;
            }
            drawTopSeedBank(g);
            drawBattlefield(g);
            drawPrinceTargetCell(g);
            drawPlacementPreview(g);
            world.getEntities().draw(g);
            drawDraggedCardGhost(g);
            if (world.isCampaignMode() && world.getBoss() != null) {
                StoryRenderer.drawBossHealthBar(g, world.getBoss());
            }
            if (world.isCampaignMode() && world.getState() == GameState.PLAYING && world.getBannerText() != null) {
                StoryRenderer.drawStageBanner(g, world.getBannerText(), world.getBannerTicks());
            }
            drawBottomBar(g);
            if (world.getState() == GameState.DIALOGUE) {
                StoryRenderer.drawDialogueOverlay(g, world, DIALOGUE_NEXT_BTN, pointer);
            } else if (world.getState() != GameState.PLAYING) {
                drawOverlay(g);
            }
        } finally {
            g.dispose();
        }
    }

    private void drawTopSeedBank(Graphics2D g) {
        boolean vn = world.isCampaignMode();
        g.setPaint(new GradientPaint(0, 0, new Color(58, 41, 29), 0, 112, WOOD_DARK));
        g.fillRect(0, 0, SCREEN_WIDTH, 112);

        // Wooden Seed Bank Tray (Gold + Unit Cards)
        g.setColor(WOOD_MID);
        g.fillRoundRect(14, 8, 408, 96, 12, 12);
        g.setColor(WOOD_BORDER);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(14, 8, 408, 96, 12, 12);

        // Gold counter slot
        g.setColor(new Color(42, 30, 22));
        g.fillRoundRect(22, 16, 78, 80, 10, 10);
        g.setColor(new Color(143, 108, 60));
        g.setStroke(new BasicStroke(1.2f));
        g.drawRoundRect(22, 16, 78, 80, 10, 10);
        g.setColor(new Color(248, 206, 82));
        g.fillOval(45, 23, 32, 32);
        g.setColor(new Color(179, 128, 30));
        g.setStroke(new BasicStroke(2f));
        g.drawOval(49, 27, 24, 24);
        String goldText = Integer.toString(world.getGold());
        g.setFont(new Font("Segoe UI", Font.BOLD, 20));
        g.setColor(GOLD);
        g.drawString(goldText, 22 + (78 - g.getFontMetrics().stringWidth(goldText)) / 2, 77);
        text(g, vn ? "VÀNG" : "GOLD", 46, 91, 9, true, MUTED);

        // Seed Cards
        drawSeedCard(g, WARRIOR_CARD, "WARRIOR", vn ? "Chiến Sĩ" : "Warrior", Warrior.PRICE, "1", placement == Placement.WARRIOR);
        drawSeedCard(g, ARCHER_CARD, "ARCHER", vn ? "Cung Thủ" : "Archer", Archer.PRICE, "2", placement == Placement.ARCHER);
        drawSeedCard(g, MAGE_CARD, "MAGE", vn ? "Pháp Sư" : "Mage", Mage.PRICE, "3", placement == Placement.MAGE);

        // Prince / Lead Knight Status & Upgrade Panel
        g.setColor(WOOD_MID);
        g.fillRoundRect(430, 8, 220, 96, 12, 12);
        g.setColor(WOOD_BORDER);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(430, 8, 220, 96, 12, 12);

        LeadKnight prince = world.getLeadKnight();
        g.setColor(new Color(42, 30, 22));
        g.fillRoundRect(437, 15, 52, 82, 8, 8);
        HeroRenderer.drawTierIcon(g, prince.getLevel(), 439, 26, 48);
        text(g, (vn ? "THỦ LĨNH  C" : "PRINCE  T") + prince.getLevel(), 495, 26, 11, true, GOLD);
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
        drawButton(g, UPGRADE_BTN, (vn ? "[U] Nâng cấp " : "[U] Upgrade  ") + upgCost, false, true, canBuyUpg);

        // Wave / Stage & Game Controls Panel
        g.setColor(WOOD_MID);
        g.fillRoundRect(654, 8, 134, 96, 12, 12);
        g.setColor(WOOD_BORDER);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(654, 8, 134, 96, 12, 12);

        if (vn && world.getCurrentStage() != null) {
            CampaignStage st = world.getCurrentStage();
            if (st.hasFinalBoss()) {
                text(g, "MÀN 3 / 3  BOSS", 663, 26, 11, true, DANGER);
                text(g, world.getKills() + " quái bị hạ", 663, 41, 10, false, MUTED);
            } else {
                text(g, "MÀN " + st.stageNumber() + "/3  ĐỢT " + world.getWave() + "/" + world.getTotalWaves(), 663, 26, 10, true, TEXT);
                text(g, world.getKills() + " đã hạ", 663, 41, 10, false, MUTED);
            }
        } else {
            text(g, "WAVE " + world.getWave() + " / " + GameWorld.TOTAL_WAVES, 663, 26, 11, true, TEXT);
            text(g, world.getKills() + " defeated", 663, 41, 10, false, MUTED);
        }

        // Progress bar
        g.setColor(new Color(34, 26, 20));
        g.fillRoundRect(663, 49, 114, 10, 6, 6);
        int progW;
        if (vn && world.getBoss() != null) {
            progW = (int) Math.round(114.0 * world.getBoss().getHp() / world.getBoss().getMaxHp());
            g.setColor(DANGER);
        } else {
            int totalMonsters = Math.max(1, world.getTotalStageMonsters());
            int progressCount = world.getFinishedMonstersCount();
            progW = (int) Math.round(114.0 * progressCount / totalMonsters);
            g.setColor(new Color(102, 212, 122));
        }
        g.fillRoundRect(663, 49, progW, 10, 6, 6);
        g.setColor(DANGER);
        g.fillPolygon(new int[] {773, 773, 765}, new int[] {45, 53, 49}, 3);
        g.setColor(TEXT);
        g.drawLine(773, 45, 773, 59);

        drawButton(g, PAUSE_BTN, world.getState() == GameState.PAUSED ? (vn ? "Tiếp" : "Play") : (vn ? "Dừng" : "Pause"), false, false, true);
        drawButton(g, RESTART_BTN, vn ? "Lại" : "Restart", false, false, true);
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

        g.setColor(new Color(62, 46, 33, 210));
        g.fillRoundRect(box.x + 5, box.y + 5, 17, 15, 5, 5);
        text(g, hotkey, box.x + 10, box.y + 16, 9, true, GOLD);

        HeroRenderer.drawCardPortrait(g, type, box.x + 25, box.y + 7, 46);

        g.setColor(new Color(52, 38, 28, 220));
        g.fillRoundRect(box.x + 3, box.y + box.height - 22, box.width - 6, 19, 6, 6);
        text(g, title, box.x + 7, box.y + box.height - 8, 10, true, TEXT);
        String costStr = cost + "g";
        g.setFont(new Font("Segoe UI", Font.BOLD, 10));
        g.setColor(affordable ? GOLD : DANGER);
        g.drawString(costStr, box.x + box.width - 7 - g.getFontMetrics().stringWidth(costStr),
                box.y + box.height - 8);
    }

    private void drawBattlefield(Graphics2D g) {
        CampaignStage.Theme theme = (world.isCampaignMode() && world.getCurrentStage() != null)
                ? world.getCurrentStage().theme()
                : CampaignStage.Theme.FOREST;

        // Soil / trim around the board
        g.setColor(theme == CampaignStage.Theme.DUNGEON ? new Color(34, 24, 38)
                : theme == CampaignStage.Theme.GATE ? new Color(56, 48, 44) : new Color(64, 52, 34));
        g.fillRect(0, 112, SCREEN_WIDTH, 416);

        // Left Castle Keep / Outpost Zone (x = 0..40)
        g.setPaint(new GradientPaint(0, 120, new Color(76, 86, 102), 40, 120, new Color(56, 64, 78)));
        g.fillRect(0, 120, 40, 400);
        g.setColor(new Color(98, 110, 128));
        for (int y = 120; y < 520; y += 20) {
            g.drawLine(0, y, 40, y);
            g.drawLine((y / 20) % 2 == 0 ? 18 : 28, y, (y / 20) % 2 == 0 ? 18 : 28, y + 20);
        }
        g.setColor(new Color(204, 158, 66, 190));
        g.fillRect(36, 120, 4, 400);

        // Right Approach / Gate / Dungeon Wall (x = 760..800)
        drawRightThemeEdge(g, theme);

        // 5x9 Battlefield Grid Tiles
        for (int row = 0; row < GridManager.ROWS; row++) {
            for (int col = 0; col < GridManager.COLS; col++) {
                int x = world.getGrid().getPixelX(col);
                int y = world.getGrid().getPixelY(row);
                boolean light = (row + col) % 2 == 0;
                Color tileColor = tileColorForTheme(theme, row, light);
                g.setColor(tileColor);
                g.fillRect(x, y, GridManager.CELL_SIZE, GridManager.CELL_SIZE);

                g.setColor(theme == CampaignStage.Theme.DUNGEON
                        ? new Color(18, 14, 24, 95)
                        : new Color(44, 92, 30, 42));
                g.drawRect(x, y, GridManager.CELL_SIZE, GridManager.CELL_SIZE);

                if (theme == CampaignStage.Theme.FOREST) {
                    for (int tuft = 0; tuft < 3; tuft++) {
                        int gx = x + 13 + Math.floorMod(row * 37 + col * 23 + tuft * 19, 56);
                        int gy = y + 16 + Math.floorMod(row * 19 + col * 31 + tuft * 17, 54);
                        g.setColor(new Color(52, 114, 34, 85));
                        g.drawLine(gx, gy, gx - 2, gy - 4);
                        g.drawLine(gx, gy, gx + 2, gy - 3);
                    }
                } else {
                    // Stone crack detail for Gate & Dungeon
                    g.setColor(new Color(255, 255, 255, 18));
                    g.drawLine(x + 12, y + 20, x + 36, y + 20);
                    g.drawLine(x + 46, y + 58, x + 68, y + 58);
                }

                if (world.getGrid().isBlocked(row, col)) {
                    g.setColor(new Color(92, 98, 104));
                    g.fillRoundRect(x + 14, y + 20, GridManager.CELL_SIZE - 28, GridManager.CELL_SIZE - 28, 18, 18);
                }
            }
        }

        // Danger tint at right edge & defense line at x=40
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

        // In Stage 3 (Dungeon), draw the Princess in her iron cage on the right side!
        if (world.isCampaignMode() && theme == CampaignStage.Theme.DUNGEON) {
            CharacterArt.drawPrincessCage(g, 746, 266, 50, 72, world.isPrincessFreed(), uiAnimTick);
        }
    }

    private static Color tileColorForTheme(CampaignStage.Theme theme, int row, boolean light) {
        return switch (theme) {
            case FOREST -> light
                    ? (row % 2 == 0 ? new Color(108, 182, 74) : new Color(100, 174, 68))
                    : (row % 2 == 0 ? new Color(90, 160, 58) : new Color(83, 152, 53));
            case GATE -> light
                    ? (row % 2 == 0 ? new Color(118, 108, 92) : new Color(110, 101, 86))
                    : (row % 2 == 0 ? new Color(98, 89, 76) : new Color(91, 82, 70));
            case DUNGEON -> light
                    ? (row % 2 == 0 ? new Color(74, 64, 86) : new Color(68, 58, 79))
                    : (row % 2 == 0 ? new Color(58, 50, 68) : new Color(53, 46, 62));
        };
    }

    private void drawRightThemeEdge(Graphics2D g, CampaignStage.Theme theme) {
        switch (theme) {
            case FOREST -> {
                g.setPaint(new GradientPaint(760, 120, new Color(46, 86, 38), 800, 120, new Color(28, 56, 24)));
                g.fillRect(760, 120, 40, 400);
                // Forest tree canopies on right border
                for (int y = 128; y < 510; y += 48) {
                    g.setColor(new Color(26, 62, 24));
                    g.fillOval(766, y, 36, 38);
                    g.setColor(new Color(44, 98, 38));
                    g.fillOval(770, y + 4, 28, 28);
                }
            }
            case GATE -> {
                // Dark Fortress Iron Gate
                g.setPaint(new GradientPaint(760, 120, new Color(62, 56, 64), 800, 120, new Color(36, 32, 38)));
                g.fillRect(760, 120, 40, 400);
                g.setColor(new Color(98, 94, 108));
                g.setStroke(new BasicStroke(3f));
                for (int x = 766; x <= 794; x += 9) {
                    g.drawLine(x, 126, x, 514);
                }
                for (int y = 150; y <= 490; y += 80) {
                    g.fillRect(760, y, 40, 6);
                }
                // Burning fortress torches
                for (int ty : new int[] {186, 446}) {
                    g.setColor(new Color(255, 146, 48, 210));
                    g.fillOval(765, ty, 12, 16);
                    g.setColor(new Color(255, 224, 96));
                    g.fillOval(768, ty + 4, 6, 8);
                }
            }
            case DUNGEON -> {
                g.setPaint(new GradientPaint(760, 120, new Color(46, 24, 48), 800, 120, new Color(22, 12, 28)));
                g.fillRect(760, 120, 40, 400);
                g.setColor(new Color(88, 52, 92, 140));
                for (int y = 120; y < 520; y += 28) {
                    g.drawLine(760, y, 800, y);
                }
                for (int ty : new int[] {162, 466}) {
                    g.setColor(new Color(188, 66, 255, 190));
                    g.fillOval(768, ty, 12, 16);
                    g.setColor(new Color(245, 180, 255));
                    g.fillOval(771, ty + 4, 6, 8);
                }
            }
        }
    }

    private void drawPrinceTargetCell(Graphics2D g) {
        LeadKnight prince = world.getLeadKnight();
        if (prince.isDead()) { return; }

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
        boolean vn = world.isCampaignMode();
        g.setPaint(new GradientPaint(0, 528, WOOD_MID, 0, SCREEN_HEIGHT, WOOD_DARK));
        g.fillRect(0, 528, SCREEN_WIDTH, 72);
        g.setColor(WOOD_BORDER);
        g.setStroke(new BasicStroke(2f));
        g.drawLine(0, 529, SCREEN_WIDTH, 529);

        String notice;
        if (placement != Placement.NONE) {
            notice = vn
                    ? "Thả hoặc nhấp vào ô trống để đặt " + placementNameVn(placement) + " (Chuột phải để hủy)."
                    : (draggingCard ? "Drop on a grass cell to deploy " : "Click a grass cell to deploy ")
                    + placement.name().toLowerCase(java.util.Locale.ROOT) + " (Right-click to cancel).";
        } else {
            notice = world.getNotice();
        }
        if (notice == null) notice = "";
        g.setFont(new Font("Segoe UI", Font.BOLD, 12));
        while (notice.length() > 0 && g.getFontMetrics().stringWidth(notice) > 740) {
            notice = notice.substring(0, notice.length() - 1);
        }
        text(g, notice, 28, 554, 12, true, TEXT);

        String controls = vn
                ? (world.getCurrentStage() != null ? world.getCurrentStage().title() + "   |   " : "")
                + "Kéo thẻ hoặc [1][2][3] Đặt tướng   |   Chuột phải / WASD Di chuyển Thủ Lĩnh   |   [U] Nâng cấp   |   [R] Chơi lại"
                : "Drag cards or [1][2][3] Deploy   |   Right-click / WASD Move Prince to Cell   |   [U] Upgrade   |   [Space] Pause   |   [R] Restart";
        text(g, controls, 28, 579, 10, false, MUTED);
    }

    private static String placementNameVn(Placement p) {
        return switch (p) {
            case WARRIOR -> "Chiến Sĩ";
            case ARCHER -> "Cung Thủ";
            case MAGE -> "Pháp Sư";
            case NONE -> "";
        };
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
        boolean vn = world.isCampaignMode();
        g.setColor(new Color(14, 12, 10, 178));
        g.fillRect(40, 120, 720, 400);
        g.setColor(new Color(44, 32, 24, 246));
        g.fillRoundRect(165, 206, 470, 212, 16, 16);
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(165, 206, 470, 212, 16, 16);

        g.setColor(s == GameState.VICTORY ? MINT : GOLD);
        g.setFont(new Font("Georgia", Font.BOLD, vn ? 24 : 30));
        if (vn) {
            centered(g, s == GameState.PAUSED ? "Tạm Dừng Trận Đấu"
                    : s == GameState.VICTORY ? "CHIẾN THẮNG! ĐÃ GIẢI CỨU CÔNG CHÚA"
                    : "THẤT BẠI! PHÒNG TUYẾN BỊ PHÁ VỠ", 260);
            g.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            g.setColor(TEXT);
            centered(g, s == GameState.PAUSED ? "Nhấn Escape hoặc Space để tiếp tục chiến đấu."
                    : s == GameState.VICTORY ? "Vương quốc Ánh Sáng đã được bình yên!"
                    : "Nhấn R hoặc nút bên dưới để thử lại màn này.", 296);
            g.setColor(MUTED);
            g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            centered(g, s == GameState.PAUSED ? "Mọi chuyển động và giao tranh đang tạm dừng."
                    : "Tổng quái bị hạ: " + world.getTotalCampaignKills()
                    + "   |   Thủ Lĩnh cấp " + world.getLeadKnight().getLevel(), 328);

            if (s == GameState.VICTORY) {
                StoryRenderer.drawActionButton(g, OVERLAY_PRIMARY_BTN, "Chơi lại từ đầu", true, pointer);
                StoryRenderer.drawActionButton(g, OVERLAY_SECONDARY_BTN, "Đấu lại Màn 3", false, pointer);
            } else if (s == GameState.GAME_OVER) {
                StoryRenderer.drawActionButton(g, OVERLAY_RETRY_BTN, "Thử lại màn này [R]", true, pointer);
            }
        } else {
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
