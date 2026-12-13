package rendering;

import entities.monsters.DemonLord;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import managers.CampaignStage;
import managers.GameWorld;

public final class StoryRenderer {
    private static final Color GOLD = new Color(246, 204, 96);
    private static final Color TEXT = new Color(246, 239, 224);
    private static final Color MUTED = new Color(202, 190, 168);

    private static final BufferedImage[] CUTSCENE_PANELS = {
            load("/res/ui/cutscene-1.png"),
            load("/res/ui/cutscene-2.png"),
            load("/res/ui/cutscene-3.png"),
            load("/res/ui/cutscene-4.png")
    };

    private static final String[] PANEL_CAPTIONS = {
            "1. Vương quốc Ánh Sáng đang yên bình dưới ánh nắng mai...",
            "2. Chúa Quỷ bất ngờ tập kích, bắt cóc Công chúa về Pháo Đài Bóng Đêm!",
            "3. Thủ Lĩnh Hiệp Sĩ cùng Chiến Sĩ, Cung Thủ, Pháp Sư lên đường giải cứu!",
            "4. Điều khiển Thủ Lĩnh nhặt vàng, bố trí đội hình chặn quân bóng tối!"
    };

    private StoryRenderer() { }

    public static void drawComicCutscene(Graphics2D g, int activePanel, int animTick,
                                         Rectangle nextBtn, Rectangle skipBtn, Point pointer) {
        g.setPaint(new GradientPaint(0, 0, new Color(28, 22, 34), 0, 600, new Color(16, 14, 22)));
        g.fillRect(0, 0, 800, 600);

        g.setColor(new Color(56, 38, 28));
        g.fillRoundRect(24, 12, 752, 42, 12, 12);
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(24, 12, 752, 42, 12, 12);
        drawCentered(g, "KINGDOM OF FREEDOM", 39, 20, true, GOLD);

        Rectangle[] panels = {
                new Rectangle(28, 66, 364, 184),
                new Rectangle(408, 66, 364, 184),
                new Rectangle(28, 262, 364, 184),
                new Rectangle(408, 262, 364, 184)
        };

        for (int i = 0; i < panels.length; i++) {
            boolean unlocked = i <= activePanel;
            boolean current = i == activePanel;
            drawComicPanel(g, panels[i], i, unlocked, current);
        }

        g.setColor(new Color(42, 31, 24, 245));
        g.fillRoundRect(24, 458, 752, 128, 14, 14);
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(24, 458, 752, 128, 14, 14);

        g.setFont(new Font("Segoe UI", Font.BOLD, 12));
        g.setColor(GOLD);
        g.drawString("Khung truyện " + (activePanel + 1) + " / 4", 42, 480);

        g.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        g.setColor(TEXT);
        List<String> wrapped = wrapText(CampaignStage.INTRO_STORY_TEXT, g.getFontMetrics(), 540);
        int ty = 502;
        for (int i = 0; i < Math.min(4, wrapped.size()); i++) {
            g.drawString(wrapped.get(i), 42, ty + i * 19);
        }

        String nextLabel = activePanel < 3 ? "Tiếp tục >" : "Vào Màn 1!";
        drawActionButton(g, nextBtn, nextLabel, true, pointer);
        drawActionButton(g, skipBtn, "Bỏ qua >>", false, pointer);
    }

    private static void drawComicPanel(Graphics2D g, Rectangle box, int index,
                                       boolean unlocked, boolean current) {
        g.setColor(current ? new Color(255, 238, 190) : new Color(216, 208, 192));
        g.fillRoundRect(box.x - 3, box.y - 3, box.width + 6, box.height + 6, 10, 10);

        Graphics2D p = (Graphics2D) g.create(box.x, box.y, box.width, box.height);
        try {
            if (!unlocked) {
                p.setColor(new Color(32, 28, 38));
                p.fillRect(0, 0, box.width, box.height);
                p.setFont(new Font("Segoe UI", Font.BOLD, 14));
                p.setColor(new Color(120, 114, 132));
                String locked = "Khung " + (index + 1) + " ...";
                p.drawString(locked, (box.width - p.getFontMetrics().stringWidth(locked)) / 2, box.height / 2);
                return;
            }

            BufferedImage panelImg = index >= 0 && index < CUTSCENE_PANELS.length ? CUTSCENE_PANELS[index] : null;
            if (panelImg != null) {
                p.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                p.drawImage(panelImg, 0, 0, box.width, box.height, null);
            } else {
                p.setColor(new Color(38, 32, 46));
                p.fillRect(0, 0, box.width, box.height);
            }

            p.setColor(new Color(22, 18, 24, 215));
            p.fillRect(0, box.height - 30, box.width, 30);
            p.setColor(GOLD);
            p.setFont(new Font("Segoe UI", Font.BOLD, 10));
            p.drawString(PANEL_CAPTIONS[index], 8, box.height - 11);
        } finally {
            p.dispose();
        }

        g.setColor(current ? GOLD : new Color(30, 22, 20));
        g.setStroke(new BasicStroke(current ? 3.2f : 2.2f));
        g.drawRoundRect(box.x - 1, box.y - 1, box.width + 2, box.height + 2, 8, 8);
    }

    public static void drawDialogueOverlay(Graphics2D g, GameWorld world, Rectangle nextBtn, Point pointer) {
        CampaignStage.DialogueLine line = world.getCurrentDialogue();
        if (line == null) return;

        g.setColor(new Color(10, 10, 16, 130));
        g.fillRect(40, 120, 720, 400);

        int bx = 56, by = 374, bw = 688, bh = 136;
        g.setColor(new Color(34, 25, 22, 246));
        g.fillRoundRect(bx, by, bw, bh, 16, 16);
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(2.2f));
        g.drawRoundRect(bx, by, bw, bh, 16, 16);

        g.setColor(new Color(54, 40, 32));
        g.fillRoundRect(bx + 14, by + 16, 96, 104, 12, 12);
        g.setColor(new Color(138, 104, 62));
        g.setStroke(new BasicStroke(1.6f));
        g.drawRoundRect(bx + 14, by + 16, 96, 104, 12, 12);
        CharacterArt.drawSpeakerPortrait(g, line.speakerKey(), bx + 22, by + 24, 80);

        Color speakerColor = switch (line.speakerKey()) {
            case "BOSS" -> new Color(236, 98, 124);
            case "PRINCESS" -> new Color(255, 192, 222);
            default -> GOLD;
        };
        g.setFont(new Font("Segoe UI", Font.BOLD, 14));
        g.setColor(speakerColor);
        g.drawString(line.speakerName(), bx + 126, by + 34);

        if (world.getDialogueCount() > 1) {
            String progress = (world.getDialogueIndex() + 1) + " / " + world.getDialogueCount();
            g.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            g.setColor(MUTED);
            g.drawString(progress, bx + bw - 56, by + 32);
        }

        g.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        g.setColor(TEXT);
        List<String> lines = wrapText("\"" + line.text() + "\"", g.getFontMetrics(), bw - 148);
        for (int i = 0; i < Math.min(3, lines.size()); i++) {
            g.drawString(lines.get(i), bx + 126, by + 60 + i * 21);
        }

        String btnLabel = world.getDialogueIndex() < world.getDialogueCount() - 1
                ? "Tiếp tục >"
                : (world.isDialogueOutro()
                ? (world.getCurrentStage() != null && world.getCurrentStage().stageNumber() < 3
                ? "Sang Màn tiếp theo >" : "Hoàn thành!")
                : "Chiến đấu!");
        drawActionButton(g, nextBtn, btnLabel, true, pointer);
    }

    public static void drawBossHealthBar(Graphics2D g, DemonLord boss) {
        if (boss == null || boss.isDead()) return;
        int x = 148, y = 104, w = 504, h = 22;
        g.setColor(new Color(26, 14, 22, 238));
        g.fillRoundRect(x, y, w, h, 10, 10);

        int barX = x + 4, barY = y + 4, barW = w - 8, barH = h - 8;
        g.setColor(new Color(52, 22, 34));
        g.fillRoundRect(barX, barY, barW, barH, 7, 7);

        int fillW = Math.max(0, (int) Math.round((double) barW * boss.getHp() / boss.getMaxHp()));
        g.setPaint(new GradientPaint(barX, barY, new Color(204, 38, 76), barX + barW, barY, new Color(148, 42, 206)));
        g.fillRoundRect(barX, barY, fillW, barH, 7, 7);

        g.setColor(new Color(246, 184, 96));
        g.setStroke(new BasicStroke(1.8f));
        g.drawRoundRect(x, y, w, h, 10, 10);

        g.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g.setColor(Color.WHITE);
        g.drawString("CHÚA QUỶ (BOSS)", x + 12, y + 15);
        String hpText = boss.getHp() + " / " + boss.getMaxHp();
        int hw = g.getFontMetrics().stringWidth(hpText);
        g.drawString(hpText, x + (w - hw) / 2, y + 15);

        String summonTxt = boss.isCastingSummon()
                ? "ĐANG TRIỆU HỒI!"
                : "Triệu hồi: " + boss.getSummonCountdownSeconds() + "s";
        g.setColor(boss.isCastingSummon() ? new Color(255, 220, 110) : new Color(235, 198, 255));
        int sw = g.getFontMetrics().stringWidth(summonTxt);
        g.drawString(summonTxt, x + w - sw - 12, y + 15);
    }

    public static void drawStageBanner(Graphics2D g, String text, int ticksRemaining) {
        if (text == null || text.isBlank() || ticksRemaining <= 0) return;
        float alpha = Math.min(1f, ticksRemaining / 24f);
        Composite before = g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive(alpha));
        int bw = 460, bh = 34;
        int bx = (800 - bw) / 2, by = 136;
        g.setColor(new Color(32, 18, 20, 220));
        g.fillRoundRect(bx, by, bw, bh, 12, 12);
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(1.8f));
        g.drawRoundRect(bx, by, bw, bh, 12, 12);
        drawCentered(g, text, by + 22, 13, true, GOLD);
        g.setComposite(before);
    }

    public static void drawActionButton(Graphics2D g, Rectangle box, String label, boolean primary, Point pointer) {
        boolean hover = pointer != null && box.contains(pointer);
        g.setColor(primary
                ? (hover ? new Color(172, 126, 44) : new Color(138, 98, 34))
                : (hover ? new Color(86, 68, 54) : new Color(56, 44, 36)));
        g.fillRoundRect(box.x, box.y, box.width, box.height, 10, 10);
        g.setColor(primary ? GOLD : new Color(156, 134, 106));
        g.setStroke(new BasicStroke(1.6f));
        g.drawRoundRect(box.x, box.y, box.width, box.height, 10, 10);
        g.setFont(new Font("Segoe UI", Font.BOLD, 12));
        g.setColor(primary ? new Color(255, 248, 224) : TEXT);
        int tw = g.getFontMetrics().stringWidth(label);
        g.drawString(label, box.x + (box.width - tw) / 2, box.y + (box.height + 10) / 2);
    }

    private static void drawCentered(Graphics2D g, String text, int y, int size, boolean bold, Color color) {
        g.setFont(new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size));
        g.setColor(color);
        int tw = g.getFontMetrics().stringWidth(text);
        g.drawString(text, (800 - tw) / 2, y);
    }

    private static List<String> wrapText(String text, FontMetrics fm, int maxWidth) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) return lines;
        String[] words = text.split("\\s+");
        StringBuilder current = new StringBuilder();
        for (String word : words) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (fm.stringWidth(candidate) <= maxWidth) {
                current.setLength(0);
                current.append(candidate);
            } else {
                if (!current.isEmpty()) lines.add(current.toString());
                current.setLength(0);
                current.append(word);
            }
        }
        if (!current.isEmpty()) lines.add(current.toString());
        return lines;
    }

    private static BufferedImage load(String resource) {
        try (InputStream stream = StoryRenderer.class.getResourceAsStream(resource)) {
            return stream == null ? null : ImageIO.read(stream);
        } catch (IOException exception) {
            System.err.println("Cannot load " + resource + ": " + exception.getMessage());
            return null;
        }
    }
}