package core;

import entities.heroes.Archer;
import entities.heroes.LeadKnight;
import entities.heroes.Mage;
import entities.heroes.Warrior;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.swing.*;
import managers.CampaignStage;
import managers.GameState;
import managers.GameWorld;
import managers.GridManager;
import rendering.CharacterArt;
import rendering.HeroRenderer;
import rendering.MapTileRenderer;
import rendering.StoryRenderer;
import rendering.VisualEffect;

/** Playable PvZ-inspired hero defense scene with custom pixel-art HUD frames, drag-and-drop cards, and 3-stage campaign. */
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
    private static final Color PARCHMENT_INK = new Color(64, 41, 22);
    private static final Color PARCHMENT_SUB = new Color(92, 60, 34);

    // Top HUD bounds matching /res/ui/upper-frame/ui-frame-top.png (800x112)
    private static final Rectangle GOLD_SLOT = new Rectangle(32, 29, 64, 50);
    private static final Rectangle WARRIOR_CARD = new Rectangle(116, 22, 97, 68);
    private static final Rectangle ARCHER_CARD = new Rectangle(217, 22, 97, 68);
    private static final Rectangle MAGE_CARD = new Rectangle(318, 22, 97, 68);
    private static final Rectangle UPGRADE_BTN = new Rectangle(490, 63, 148, 21);
    private static final Rectangle PAUSE_BTN = new Rectangle(672, 33, 46, 46);
    private static final Rectangle MENU_BTN = new Rectangle(724, 33, 46, 46);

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
    private final Runnable onOpenMenu;

    // Custom HUD artwork
    private final BufferedImage topFrameImg;
    private final BufferedImage bottomFrameImg;
    private final BufferedImage warriorCardImg;
    private final BufferedImage archerCardImg;
    private final BufferedImage mageCardImg;
    private final BufferedImage pauseBtnImg;
    private final BufferedImage menuBtnImg;

    private Placement placement = Placement.NONE;
    private boolean dragPending;
    private boolean draggingCard;
    private boolean wasSelectedBeforePress;
    private Point pressPoint;
    private Point pointer;
    private int uiAnimTick;

    private void syncBackgroundMusic() {
        GameState state = world.getState();

        if (state == GameState.CUTSCENE) {
            AudioManager.play(AudioManager.Track.CUTSCENE);
            return;
        }

        if (state == GameState.PLAYING || state == GameState.DIALOGUE) {
            // Màn 3 là màn đấu Boss Chúa Quỷ (world.getBoss() != null)
            boolean isMap3 = world.getBoss() != null
                    || (world.getCurrentStage() != null
                    && world.getCurrentStage().title().contains("3"));
            AudioManager.play(isMap3 ? AudioManager.Track.MAP_3 : AudioManager.Track.MAP_1_2);
            return;
        }

        AudioManager.play(AudioManager.Track.INTRO_OUTRO);
    }

    public GamePanel() {
        this(null);
    }

    public GamePanel(Runnable onOpenMenu) {
        this.onOpenMenu = onOpenMenu;
        this.topFrameImg = loadImage("/res/ui/upper-frame/ui-frame-top.png");
        this.bottomFrameImg = loadImage("/res/ui/lower-frame/ui-frame-down.png");
        this.warriorCardImg = loadFirstAvailable(
                "/res/ui/upper-frame/warrior-card.png",
                "/res/ui/upper-frame/card-warrior.png",
                "/res/ui/upper-frame/warrior.png",
                "/res/ui/upper-frame/pawn-card.png",
                "/res/ui/upper-frame/pawn.png",
                "/res/ui/upper-frame/card-1.png"
        );
        this.archerCardImg = loadFirstAvailable(
                "/res/ui/upper-frame/archer-card.png",
                "/res/ui/upper-frame/card-archer.png",
                "/res/ui/upper-frame/archer.png",
                "/res/ui/upper-frame/card-2.png"
        );
        this.mageCardImg = loadFirstAvailable(
                "/res/ui/upper-frame/mage-card.png",
                "/res/ui/upper-frame/card-mage.png",
                "/res/ui/upper-frame/mage.png",
                "/res/ui/upper-frame/card-3.png"
        );
        this.pauseBtnImg = loadImage("/res/ui/button/pause.png");
        this.menuBtnImg = loadImage("/res/ui/button/menu.png");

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

    public void pauseGame() {
        if (world.getState() == GameState.PLAYING) {
            world.togglePause();
        }
        inputHandler.isPaused = world.getState() == GameState.PAUSED;
    }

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
            } else if (MENU_BTN.contains(p)) {
                handleMenuButton();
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
            case KeyEvent.VK_M -> AudioManager.toggleMute();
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

    private void handleMenuButton() {
        pauseGame();
        clearPlacement();
        if (onOpenMenu != null) {
            onOpenMenu.run();
        } else {
            Container parent = getParent();
            if (parent != null && parent.getLayout() instanceof CardLayout cardLayout) {
                cardLayout.first(parent);
            }
        }
        AudioManager.play(AudioManager.Track.INTRO_OUTRO);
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
        } else if (pointer != null && (PAUSE_BTN.contains(pointer) || MENU_BTN.contains(pointer)
                || UPGRADE_BTN.contains(pointer) || cardAt(pointer) != Placement.NONE)) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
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
        syncBackgroundMusic();
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (world.getState() == GameState.CUTSCENE) {
                StoryRenderer.drawComicCutscene(g, world.getCutscenePanel(), uiAnimTick,
                        CUTSCENE_NEXT_BTN, CUTSCENE_SKIP_BTN, pointer);
                return;
            }

            boolean bossSummoning = world.isCampaignMode()
                    && world.getState() == GameState.PLAYING
                    && world.getBoss() != null
                    && !world.getBoss().isDead()
                    && world.getBoss().isCastingSummon();

            int shakeX = 0;
            int shakeY = 0;
            if (bossSummoning) {
                double pulse = 0.7 + 0.3 * Math.sin(uiAnimTick * 0.45);
                shakeX = (int) Math.round(((uiAnimTick % 2 == 0) ? 1 : -1) * 4.0 * pulse);
                shakeY = (int) Math.round(Math.sin(uiAnimTick * 1.7) * 3.0 * pulse);
            }

            // Rung lắc toàn bộ khu vực sân đấu & thực thể
            g.translate(shakeX, shakeY);
            drawBattlefield(g);
            drawPrinceTargetCell(g);
            drawPlacementPreview(g);
            world.getEntities().draw(g);
            g.translate(-shakeX, -shakeY);

            // Ánh tím ma thuật nhấp nháy nhẹ ở rìa sân đấu khi Boss triệu hồi
            if (bossSummoning) {
                int pulseAlpha = 28 + (int) Math.round(18 * Math.sin(uiAnimTick * 0.35));
                g.setColor(new Color(148, 42, 212, pulseAlpha));
                g.fillRect(0, 112, SCREEN_WIDTH, 416);
            }

            // Giữ các thanh HUD cố định để nút bấm không bị lệch vị trí chuột
            drawTopSeedBank(g);
            drawBottomBar(g);
            drawDraggedCardGhost(g);

            if (world.isCampaignMode() && world.getBoss() != null) {
                StoryRenderer.drawBossHealthBar(g, world.getBoss());
            }
            if (world.isCampaignMode() && world.getState() == GameState.PLAYING && world.getBannerText() != null) {
                StoryRenderer.drawStageBanner(g, world.getBannerText(), world.getBannerTicks());
            }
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
        g.setColor(WOOD_DARK);
        g.fillRect(0, 0, SCREEN_WIDTH, 112);

        if (topFrameImg != null) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(topFrameImg, 0, 0, SCREEN_WIDTH, 112, null);
        } else {
            g.setPaint(new GradientPaint(0, 0, new Color(58, 41, 29), 0, 112, WOOD_DARK));
            g.fillRect(0, 0, SCREEN_WIDTH, 112);
            g.setColor(WOOD_MID);
            g.fillRoundRect(14, 8, 400, 96, 12, 12);
            g.fillRoundRect(422, 8, 232, 96, 12, 12);
            g.fillRoundRect(662, 8, 124, 96, 12, 12);
        }

        // 1. Left Gold Counter Slot (nằm gọn trong lòng ô vuông y = 33..81)
        VisualEffect.drawCoin(g, GOLD_SLOT.x + 21, GOLD_SLOT.y + 2, 22, 22, uiAnimTick);
        String goldText = Integer.toString(world.getGold());
        g.setFont(new Font("Segoe UI", Font.BOLD, 15));
        int gx = GOLD_SLOT.x + (GOLD_SLOT.width - g.getFontMetrics().stringWidth(goldText)) / 2;
        drawShadowText(g, goldText, gx, GOLD_SLOT.y + 38, GOLD);
        String goldLabel = vn ? "VÀNG" : "GOLD";
        g.setFont(new Font("Segoe UI", Font.BOLD, 8));
        int lx = GOLD_SLOT.x + (GOLD_SLOT.width - g.getFontMetrics().stringWidth(goldLabel)) / 2;
        drawShadowText(g, goldLabel, lx, GOLD_SLOT.y + 49, MUTED);

        // 2. Center-Left 3 Unit Cards from /res/ui/upper-frame/...
        drawSeedCard(g, WARRIOR_CARD, warriorCardImg, "WARRIOR", vn ? "Chiến Sĩ" : "Warrior",
                Warrior.PRICE, "1", placement == Placement.WARRIOR);
        drawSeedCard(g, ARCHER_CARD, archerCardImg, "ARCHER", vn ? "Cung Thủ" : "Archer",
                Archer.PRICE, "2", placement == Placement.ARCHER);
        drawSeedCard(g, MAGE_CARD, mageCardImg, "MAGE", vn ? "Pháp Sư" : "Mage",
                Mage.PRICE, "3", placement == Placement.MAGE);

        // 3. Center-Right Lead Knight Info & Upgrade (nằm gọn trong y = 25..84)
        LeadKnight prince = world.getLeadKnight();
        g.setColor(new Color(42, 28, 19, 210));
        g.fillRoundRect(440, 29, 44, 55, 7, 7);
        g.setColor(new Color(128, 94, 54));
        g.setStroke(new BasicStroke(1.2f));
        g.drawRoundRect(440, 29, 44, 55, 7, 7);
        HeroRenderer.drawTierIcon(g, prince.getLevel(), 441, 34, 42);

        String title = (vn ? "THỦ LĨNH C" : "PRINCE T") + prince.getLevel();
        g.setFont(new Font("Segoe UI", Font.BOLD, 11));
        drawShadowText(g, title, 490, 38, GOLD);

        String hpStr = prince.getHp() + "/" + prince.getMaxHp();
        g.setFont(new Font("Segoe UI", Font.BOLD, 10));
        int hpTextX = 638 - g.getFontMetrics().stringWidth(hpStr);
        drawShadowText(g, hpStr, hpTextX, 38, TEXT);

        g.setColor(new Color(32, 22, 16, 225));
        g.fillRoundRect(490, 42, 148, 5, 3, 3);
        g.setColor(MINT);
        int hpW = Math.max(0, (int) Math.round(148.0 * prince.getHp() / Math.max(1, prince.getMaxHp())));
        g.fillRoundRect(490, 42, hpW, 5, 3, 3);

        String stats = "DMG " + prince.getDamage() + "  /  "
                + String.format(Locale.ROOT, "%.2fs", prince.getCooldown() / 60.0);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        drawShadowText(g, stats, 490, 58, MUTED);

        String upgCost = prince.isDead() ? "--" : prince.canUpgrade() ? prince.nextUpgradeCost() + "g" : "MAX";
        boolean canBuyUpg = world.getState() == GameState.PLAYING && prince.canUpgrade()
                && world.getGold() >= prince.nextUpgradeCost();
        drawButton(g, UPGRADE_BTN, (vn ? "[U] Nâng cấp " : "[U] Upgrade ") + upgCost, false, true, canBuyUpg);

        // 4. Far-Right Custom Buttons (/res/ui/button/pause.png & menu.png)
        drawImageButton(g, PAUSE_BTN, pauseBtnImg, new Color(214, 78, 146),
                world.getState() == GameState.PAUSED ? "▶" : "||", world.getState() == GameState.PAUSED);
        drawImageButton(g, MENU_BTN, menuBtnImg, new Color(54, 128, 224), "≡", false);
    }

    private void drawSeedCard(Graphics2D g, Rectangle box, BufferedImage cardArt, String type,
                              String title, int cost, String hotkey, boolean selected) {
        boolean affordable = world.getGold() >= cost && world.getState() == GameState.PLAYING;
        boolean hover = pointer != null && box.contains(pointer);
        int liftY = (hover && affordable && !selected) ? -2 : 0;

        if (cardArt != null) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(cardArt, box.x, box.y + liftY, box.width, box.height, null);
            if (!affordable) {
                g.setColor(new Color(20, 15, 12, 125));
                g.fillRoundRect(box.x + 1, box.y + liftY + 1, box.width - 2, box.height - 2, 6, 6);
            }
        } else {
            g.setColor(selected ? new Color(252, 245, 215)
                    : affordable ? new Color(235, 224, 194) : new Color(138, 128, 112));
            g.fillRoundRect(box.x, box.y + liftY, box.width, box.height, 8, 8);
            g.setColor(new Color(62, 46, 33, 210));
            g.fillRoundRect(box.x + 5, box.y + liftY + 5, 16, 14, 4, 4);
            text(g, hotkey, box.x + 10, box.y + liftY + 15, 9, true, GOLD);
            HeroRenderer.drawCardPortrait(g, type, box.x + 25, box.y + liftY + 5, 42);
            g.setColor(new Color(52, 38, 28, 220));
            g.fillRoundRect(box.x + 3, box.y + liftY + box.height - 19, box.width - 6, 16, 5, 5);
            text(g, title, box.x + 6, box.y + liftY + box.height - 7, 9, true, TEXT);
            String costStr = cost + "g";
            g.setFont(new Font("Segoe UI", Font.BOLD, 9));
            g.setColor(affordable ? GOLD : DANGER);
            g.drawString(costStr, box.x + box.width - 6 - g.getFontMetrics().stringWidth(costStr),
                    box.y + liftY + box.height - 7);
        }

        if (selected || (hover && affordable)) {
            g.setColor(selected ? MINT : GOLD);
            g.setStroke(new BasicStroke(selected ? 2.4f : 1.6f));
            g.drawRoundRect(box.x, box.y + liftY, box.width, box.height, 6, 6);
        }
    }

    private void drawImageButton(Graphics2D g, Rectangle box, BufferedImage icon,
                                 Color fallbackColor, String fallbackLabel, boolean active) {
        boolean hover = pointer != null && box.contains(pointer);
        int expand = hover ? 2 : 0;
        int x = box.x - expand / 2;
        int y = box.y - expand / 2 - (hover ? 1 : 0);
        int w = box.width + expand;
        int h = box.height + expand;

        if (icon != null) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(icon, x, y, w, h, null);
        } else {
            g.setColor(fallbackColor);
            g.fillRoundRect(x, y, w, h, 8, 8);
            g.setFont(new Font("Segoe UI", Font.BOLD, 16));
            g.setColor(Color.WHITE);
            int tw = g.getFontMetrics().stringWidth(fallbackLabel);
            g.drawString(fallbackLabel, x + (w - tw) / 2, y + (h + 12) / 2);
        }

        if (active || hover) {
            g.setColor(active ? MINT : new Color(255, 232, 132, 220));
            g.setStroke(new BasicStroke(2f));
            g.drawRoundRect(x, y, w, h, 8, 8);
        }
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
                MapTileRenderer.drawTile(g, theme, row, col, x, y, GridManager.CELL_SIZE);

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

    private void drawRightThemeEdge(Graphics2D g, CampaignStage.Theme theme) {
        switch (theme) {
            case FOREST -> {
                g.setPaint(new GradientPaint(760, 120, new Color(46, 86, 38), 800, 120, new Color(28, 56, 24)));
                g.fillRect(760, 120, 40, 400);
                for (int y = 128; y < 510; y += 48) {
                    g.setColor(new Color(26, 62, 24));
                    g.fillOval(766, y, 36, 38);
                    g.setColor(new Color(44, 98, 38));
                    g.fillOval(770, y + 4, 28, 28);
                }
            }
            case GATE -> {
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
        g.setColor(WOOD_DARK);
        g.fillRect(0, 528, SCREEN_WIDTH, 72);

        if (bottomFrameImg != null) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(bottomFrameImg, 0, 528, SCREEN_WIDTH, 72, null);
        } else {
            g.setPaint(new GradientPaint(0, 528, WOOD_MID, 0, SCREEN_HEIGHT, WOOD_DARK));
            g.fillRect(0, 528, SCREEN_WIDTH, 72);
            g.setColor(WOOD_BORDER);
            g.setStroke(new BasicStroke(2f));
            g.drawLine(0, 529, SCREEN_WIDTH, 529);
        }

        // 1. Left Parchment Scroll: Stage Title + Gameplay Notice
        int scrollCenterX = 222;
        int maxScrollTextW = 338;

        String stageTitle;
        if (vn && world.getCurrentStage() != null) {
            stageTitle = world.getCurrentStage().title().toUpperCase(Locale.ROOT);
        } else {
            stageTitle = "KINGDOM OF FREEDOM";
        }
        int titleSize = 14;
        g.setFont(new Font("Segoe UI", Font.BOLD, titleSize));
        while (titleSize > 11 && g.getFontMetrics().stringWidth(stageTitle) > maxScrollTextW) {
            titleSize--;
            g.setFont(new Font("Segoe UI", Font.BOLD, titleSize));
        }
        g.setColor(PARCHMENT_INK);
        int titleX = scrollCenterX - g.getFontMetrics().stringWidth(stageTitle) / 2;
        g.drawString(stageTitle, titleX, 563);

        String notice;
        if (placement != Placement.NONE) {
            notice = vn
                    ? "Thả hoặc nhấp vào ô trống để đặt " + placementNameVn(placement) + " (Chuột phải để hủy)"
                    : "Click a grass cell to deploy " + placement.name().toLowerCase(Locale.ROOT);
        } else {
            notice = world.getNotice();
        }
        if (notice == null) notice = "";
        Font baseNoticeFont = new Font("Segoe UI", Font.BOLD, 10);
        float noticeSize = 10f;
        g.setFont(baseNoticeFont.deriveFont(noticeSize));
        while (noticeSize > 8.5f && g.getFontMetrics().stringWidth(notice) > maxScrollTextW) {
            noticeSize -= 0.5f;
            g.setFont(baseNoticeFont.deriveFont(noticeSize));
        }
        while (notice.length() > 3 && g.getFontMetrics().stringWidth(notice) > maxScrollTextW) {
            notice = notice.substring(0, notice.length() - 4) + "...";
        }
        g.setColor(PARCHMENT_SUB);
        int noticeX = scrollCenterX - g.getFontMetrics().stringWidth(notice) / 2;
        g.drawString(notice, noticeX, 578);

        // 2. Right Wooden Frame: Wave / Kills Text + Monster Wave Progress Bar
        String waveLabel;
        String killLabel;
        if (vn && world.getCurrentStage() != null) {
            CampaignStage st = world.getCurrentStage();
            if (st.hasFinalBoss()) {
                waveLabel = "MÀN 3/3 BOSS";
                killLabel = world.getKills() + " QUÁI HẠ";
            } else {
                waveLabel = "ĐỢT " + world.getWave() + "/" + world.getTotalWaves();
                killLabel = world.getKills() + " ĐÃ HẠ";
            }
        } else {
            waveLabel = "WAVE " + world.getWave() + "/" + GameWorld.TOTAL_WAVES;
            killLabel = world.getKills() + " KILLS";
        }

        g.setFont(new Font("Segoe UI", Font.BOLD, 12));
        drawShadowText(g, waveLabel, 462, 561, Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 11));
        drawShadowText(g, killLabel, 462, 578, new Color(242, 234, 218));

        // Progress Bar Track (x = 556..728, y = 561, h = 11)
        int trackX = 556;
        int trackY = 561;
        int trackW = 172;
        int trackH = 11;

        double ratio;
        if (vn && world.getBoss() != null) {
            ratio = (double) world.getBoss().getHp() / Math.max(1, world.getBoss().getMaxHp());
        } else {
            int totalMonsters = Math.max(1, world.getTotalStageMonsters());
            ratio = (double) world.getFinishedMonstersCount() / totalMonsters;
        }
        ratio = Math.max(0.0, Math.min(1.0, ratio));
        int progW = (int) Math.round(trackW * ratio);

        // Outer dark border & inner wood trough
        g.setColor(new Color(38, 24, 16));
        g.fillRoundRect(trackX - 2, trackY - 2, trackW + 4, trackH + 4, 8, 8);
        g.setColor(new Color(86, 56, 36));
        g.fillRoundRect(trackX, trackY, trackW, trackH, 6, 6);

        // Filled orange-tan wave bar
        if (progW > 0) {
            g.setPaint(new GradientPaint(trackX, trackY, new Color(224, 164, 92),
                    trackX, trackY + trackH, new Color(182, 122, 58)));
            g.fillRoundRect(trackX, trackY, progW, trackH, 6, 6);
        }

        // Wave dividers on track
        int totalWaves = vn ? Math.max(1, world.getTotalWaves()) : GameWorld.TOTAL_WAVES;
        g.setColor(new Color(48, 30, 20, 170));
        for (int i = 1; i < totalWaves; i++) {
            int divX = trackX + (trackW * i) / totalWaves;
            g.drawLine(divX, trackY + 1, divX, trackY + trackH - 2);
        }

        // Castle Tower icon at right end of bar
        drawMiniCastleTower(g, trackX + trackW + 5, trackY - 9);

        // Horned Monster Skull marker at current progress position
        drawMiniMonsterSkull(g, trackX + progW, trackY + trackH / 2);
    }

    private static void drawMiniMonsterSkull(Graphics2D g, int cx, int cy) {
        // Left & right horns
        g.setColor(new Color(52, 42, 34));
        g.fillRect(cx - 10, cy - 9, 4, 5);
        g.fillRect(cx + 6, cy - 9, 4, 5);
        g.setColor(new Color(228, 214, 184));
        g.fillRect(cx - 9, cy - 8, 2, 4);
        g.fillRect(cx + 7, cy - 8, 2, 4);

        // Skull outline & green face
        g.setColor(new Color(36, 48, 26));
        g.fillRoundRect(cx - 8, cy - 6, 16, 12, 5, 5);
        g.fillRect(cx - 5, cy + 5, 10, 4);

        g.setColor(new Color(142, 186, 92));
        g.fillRoundRect(cx - 7, cy - 5, 14, 10, 4, 4);
        g.fillRect(cx - 4, cy + 4, 8, 4);

        // Dark eye sockets & teeth gaps
        g.setColor(new Color(32, 40, 24));
        g.fillRect(cx - 5, cy - 2, 3, 3);
        g.fillRect(cx + 2, cy - 2, 3, 3);
        g.fillRect(cx - 2, cy + 5, 1, 3);
        g.fillRect(cx + 1, cy + 5, 1, 3);
    }

    private static void drawMiniCastleTower(Graphics2D g, int x, int y) {
        // Dark pixel outline
        g.setColor(new Color(44, 46, 52));
        g.fillRect(x, y, 20, 7);
        g.fillRect(x + 2, y + 6, 16, 20);

        // Stone grey battlements & body
        g.setColor(new Color(176, 182, 190));
        g.fillRect(x + 1, y + 1, 4, 5);
        g.fillRect(x + 8, y + 1, 4, 5);
        g.fillRect(x + 15, y + 1, 4, 5);
        g.fillRect(x + 3, y + 6, 14, 19);

        // Shading & arched doorway
        g.setColor(new Color(132, 138, 148));
        g.fillRect(x + 13, y + 6, 4, 19);
        g.setColor(new Color(62, 66, 74));
        g.fillRect(x + 8, y + 9, 4, 4);
        g.fillRect(x + 7, y + 16, 6, 9);
    }

    private static void drawShadowText(Graphics2D g, String text, int x, int y, Color color) {
        g.setColor(new Color(28, 18, 12, 220));
        g.drawString(text, x + 1, y + 1);
        g.setColor(color);
        g.drawString(text, x, y);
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
        g.fillRoundRect(box.x, box.y, box.width, box.height, 7, 7);
        g.setColor(selected ? MINT : accent ? (enabled ? GOLD : new Color(102, 86, 64)) : WOOD_BORDER);
        g.setStroke(new BasicStroke(1.3f));
        g.drawRoundRect(box.x, box.y, box.width, box.height, 7, 7);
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
        g.setFont(new Font("Segoe UI", Font.BOLD, vn ? 24 : 30));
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

    private static BufferedImage loadFirstAvailable(String... paths) {
        for (String path : paths) {
            BufferedImage img = loadImage(path);
            if (img != null) return img;
        }
        return null;
    }

    private static BufferedImage loadImage(String resource) {
        try (InputStream stream = GamePanel.class.getResourceAsStream(resource)) {
            return stream == null ? null : ImageIO.read(stream);
        } catch (IOException exception) {
            System.err.println("Cannot load " + resource + ": " + exception.getMessage());
            return null;
        }
    }
}