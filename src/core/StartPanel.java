package core;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import javax.swing.JPanel;

public class StartPanel extends JPanel {
    public static final int WIDTH = 800;
    public static final int HEIGHT = 600;

    private static final int BUTTON_SIZE = 114;
    private static final int BUTTON_Y = 465;
    private static final Rectangle SETTING_BOUNDS = new Rectangle(238, BUTTON_Y, BUTTON_SIZE, BUTTON_SIZE);
    private static final Rectangle START_BOUNDS = new Rectangle(352, BUTTON_Y, BUTTON_SIZE, BUTTON_SIZE);
    private static final Rectangle HOW_TO_PLAY_BOUNDS = new Rectangle(466, BUTTON_Y, BUTTON_SIZE, BUTTON_SIZE);

    private static final Rectangle GUIDE_MODAL = new Rectangle(110, 68, 580, 464);
    private static final Rectangle CLOSE_GUIDE_BTN = new Rectangle(320, 474, 160, 40);

    private static final Color GOLD = new Color(246, 204, 96);
    private static final Color TEXT_LIGHT = new Color(246, 239, 224);
    private static final Color TEXT_MUTED = new Color(208, 196, 174);

    private final BufferedImage backgroundImage;
    private final BufferedImage settingIcon;
    private final BufferedImage startIcon;
    private final BufferedImage howToPlayIcon;
    private final Runnable onStartGame;

    private Point hoverPoint;
    private boolean showHowToPlay;

    public StartPanel(Runnable onStartGame) {
        AudioManager.play(AudioManager.Track.INTRO_OUTRO);
        this.onStartGame = onStartGame;
        this.backgroundImage = loadImage("/res/ui/start-screen.png");
        this.settingIcon = loadImage("/res/ui/button/setting.png");
        this.startIcon = loadImage("/res/ui/button/play.png");
        this.howToPlayIcon = loadImage("/res/ui/button/how-to-play.png");

        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setFocusable(true);
        installListeners();
    }

    private void installListeners() {
        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                hoverPoint = e.getPoint();
                updateCursor();
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverPoint = null;
                setCursor(Cursor.getDefaultCursor());
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                handleClick(e.getPoint());
            }
        };
        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE && showHowToPlay) {
                    showHowToPlay = false;
                    updateCursor();
                    repaint();
                } else if (e.getKeyCode() == KeyEvent.VK_ENTER && !showHowToPlay && onStartGame != null) {
                    onStartGame.run();
                }
            }
        });
    }

    private void handleClick(Point p) {
        if (showHowToPlay) {
            if (CLOSE_GUIDE_BTN.contains(p) || !GUIDE_MODAL.contains(p)) {
                showHowToPlay = false;
                updateCursor();
                repaint();
            }
            return;
        }

        if (START_BOUNDS.contains(p)) {
            if (onStartGame != null) {
                onStartGame.run();
            }
        } else if (HOW_TO_PLAY_BOUNDS.contains(p)) {
            showHowToPlay = true;
            updateCursor();
            repaint();
        } else if (SETTING_BOUNDS.contains(p)) {
            repaint();
        }
    }

    private void updateCursor() {
        if (hoverPoint == null) {
            setCursor(Cursor.getDefaultCursor());
            return;
        }
        boolean interactive;
        if (showHowToPlay) {
            interactive = CLOSE_GUIDE_BTN.contains(hoverPoint);
        } else {
            interactive = SETTING_BOUNDS.contains(hoverPoint)
                    || START_BOUNDS.contains(hoverPoint)
                    || HOW_TO_PLAY_BOUNDS.contains(hoverPoint);
        }
        setCursor(interactive ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

            if (backgroundImage != null) {
                g.drawImage(backgroundImage, 0, 0, getWidth(), getHeight(), null);
            } else {
                g.setColor(new Color(22, 18, 28));
                g.fillRect(0, 0, getWidth(), getHeight());
            }

            drawButton(g, settingIcon, SETTING_BOUNDS, new Color(72, 158, 92), "SETTING");
            drawButton(g, startIcon, START_BOUNDS, new Color(224, 122, 46), "START");
            drawButton(g, howToPlayIcon, HOW_TO_PLAY_BOUNDS, new Color(116, 156, 174), "?");

            if (showHowToPlay) {
                drawHowToPlayOverlay(g);
            }
        } finally {
            g.dispose();
        }
    }

    private void drawButton(Graphics2D g, BufferedImage icon, Rectangle bounds, Color fallbackColor, String label) {
        boolean hovered = !showHowToPlay && hoverPoint != null && bounds.contains(hoverPoint);
        int expand = hovered ? 4 : 0;
        int x = bounds.x - expand / 2;
        int y = bounds.y - expand / 2 - (hovered ? 2 : 0);
        int w = bounds.width + expand;
        int h = bounds.height + expand;

        if (icon != null) {
            g.drawImage(icon, x, y, w, h, null);
        } else {
            g.setColor(fallbackColor);
            g.fillRoundRect(x, y, w, h, 14, 14);
            g.setColor(Color.WHITE);
            g.setFont(new Font("Segoe UI", Font.BOLD, 16));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(label, x + (w - fm.stringWidth(label)) / 2, y + (h + fm.getAscent()) / 2 - 2);
        }

        if (hovered) {
            g.setColor(new Color(255, 232, 132, 220));
            g.setStroke(new BasicStroke(2.5f));
            g.drawRoundRect(x - 1, y - 1, w + 2, h + 2, 12, 12);
        }
    }

    private void drawHowToPlayOverlay(Graphics2D g) {
        g.setColor(new Color(10, 8, 16, 195));
        g.fillRect(0, 0, getWidth(), getHeight());

        g.setColor(new Color(36, 26, 22, 248));
        g.fillRoundRect(GUIDE_MODAL.x, GUIDE_MODAL.y, GUIDE_MODAL.width, GUIDE_MODAL.height, 18, 18);
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(2.4f));
        g.drawRoundRect(GUIDE_MODAL.x, GUIDE_MODAL.y, GUIDE_MODAL.width, GUIDE_MODAL.height, 18, 18);

        g.setFont(new Font("Segoe UI", Font.BOLD, 22));
        g.setColor(GOLD);
        String title = "HƯỚNG DẪN CHƠI";
        int titleW = g.getFontMetrics().stringWidth(title);
        g.drawString(title, GUIDE_MODAL.x + (GUIDE_MODAL.width - titleW) / 2, GUIDE_MODAL.y + 42);

        g.setColor(new Color(138, 104, 62));
        g.drawLine(GUIDE_MODAL.x + 28, GUIDE_MODAL.y + 56, GUIDE_MODAL.x + GUIDE_MODAL.width - 28, GUIDE_MODAL.y + 56);

        int textX = GUIDE_MODAL.x + 32;
        int y = GUIDE_MODAL.y + 88;
        y = drawGuideSection(g, textX, y, "1. Mục tiêu trận đấu",
                "Ngăn chặn quái vật vượt qua ranh giới bên trái và tiêu diệt Chúa Quỷ ở màn cuối để giải cứu Công Chúa.");
        y = drawGuideSection(g, textX, y, "2. Điều khiển Thủ Lĩnh Hiệp Sĩ",
                "Chuột phải vào vị trí trên sân (hoặc dùng W A S D) để di chuyển. Thủ Lĩnh tự động đánh quái trong tầm gần.");
        y = drawGuideSection(g, textX, y, "3. Triệu hồi đồng minh & Nâng cấp",
                "Bấm phím [1] Chiến Sĩ (4g), [2] Cung Thủ (5g), [3] Pháp Sư (7g) hoặc kéo thả thẻ vào ô trống. Bấm [U] để nâng cấp Thủ Lĩnh.");
        drawGuideSection(g, textX, y, "4. Phím tắt hỗ trợ",
                "Phím [Esc] để tạm dừng trận đấu. Phím [R] để chơi lại màn hiện tại.");

        boolean closeHover = hoverPoint != null && CLOSE_GUIDE_BTN.contains(hoverPoint);
        g.setColor(closeHover ? new Color(176, 128, 44) : new Color(138, 98, 34));
        g.fillRoundRect(CLOSE_GUIDE_BTN.x, CLOSE_GUIDE_BTN.y, CLOSE_GUIDE_BTN.width, CLOSE_GUIDE_BTN.height, 12, 12);
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(1.8f));
        g.drawRoundRect(CLOSE_GUIDE_BTN.x, CLOSE_GUIDE_BTN.y, CLOSE_GUIDE_BTN.width, CLOSE_GUIDE_BTN.height, 12, 12);

        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.setColor(TEXT_LIGHT);
        String closeLabel = "Đóng [ESC]";
        int cw = g.getFontMetrics().stringWidth(closeLabel);
        g.drawString(closeLabel, CLOSE_GUIDE_BTN.x + (CLOSE_GUIDE_BTN.width - cw) / 2, CLOSE_GUIDE_BTN.y + 25);
    }

    private int drawGuideSection(Graphics2D g, int x, int y, String heading, String body) {
        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.setColor(GOLD);
        g.drawString(heading, x, y);

        g.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        g.setColor(TEXT_MUTED);
        int maxWidth = GUIDE_MODAL.width - 64;
        String[] words = body.split("\\s+");
        StringBuilder line = new StringBuilder();
        int currentY = y + 20;

        for (String word : words) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (g.getFontMetrics().stringWidth(candidate) <= maxWidth) {
                line.setLength(0);
                line.append(candidate);
            } else {
                g.drawString(line.toString(), x, currentY);
                currentY += 18;
                line.setLength(0);
                line.append(word);
            }
        }
        if (!line.isEmpty()) {
            g.drawString(line.toString(), x, currentY);
            currentY += 26;
        }
        return currentY;
    }

    private static BufferedImage loadImage(String path) {
        try (InputStream stream = StartPanel.class.getResourceAsStream(path)) {
            return stream == null ? null : ImageIO.read(stream);
        } catch (IOException e) {
            System.err.println("Cannot load " + path + ": " + e.getMessage());
            return null;
        }
    }
}