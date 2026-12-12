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
import java.util.ArrayList;
import java.util.List;
import managers.CampaignStage;
import managers.GameWorld;

/**
 * Renders the opening 4-panel comic cutscene, RPG dialogue boxes with character portraits,
 * Final Boss HP bar, and wave/event banners.
 */
public final class StoryRenderer {
    private static final Color GOLD = new Color(246, 204, 96);
    private static final Color TEXT = new Color(246, 239, 224);
    private static final Color MUTED = new Color(202, 190, 168);

    private static final String[] PANEL_CAPTIONS = {
        "1. Vương quốc Ánh Sáng đang yên bình dưới ánh nắng mai...",
        "2. Chúa Quỷ bất ngờ tập kích, bắt cóc Công chúa về Pháo Đài Bóng Đêm!",
        "3. Thủ Lĩnh Hiệp Sĩ cùng Chiến Sĩ, Cung Thủ, Pháp Sư lên đường giải cứu!",
        "4. Điều khiển Thủ Lĩnh nhặt vàng, bố trí đội hình chặn quân bóng tối!"
    };

    private StoryRenderer() { }

    public static void drawComicCutscene(Graphics2D g, int activePanel, int animTick,
                                         Rectangle nextBtn, Rectangle skipBtn, Point pointer) {
        // Dark comic page backdrop
        g.setPaint(new GradientPaint(0, 0, new Color(28, 22, 34), 0, 600, new Color(16, 14, 22)));
        g.fillRect(0, 0, 800, 600);

        // Header banner
        g.setColor(new Color(56, 38, 28));
        g.fillRoundRect(24, 12, 752, 42, 12, 12);
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(24, 12, 752, 42, 12, 12);
        drawCentered(g, "VƯƠNG QUỐC ÁNH SÁNG  —  CỐT TRUYỆN MỞ ĐẦU", 39, 18, true, GOLD);

        // 2x2 Comic Panels
        Rectangle[] panels = {
            new Rectangle(28, 66, 364, 184),
            new Rectangle(408, 66, 364, 184),
            new Rectangle(28, 262, 364, 184),
            new Rectangle(408, 262, 364, 184)
        };

        for (int i = 0; i < panels.length; i++) {
            boolean unlocked = i <= activePanel;
            boolean current = i == activePanel;
            drawComicPanel(g, panels[i], i, unlocked, current, animTick);
        }

        // Bottom story narration box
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

        // Buttons
        String nextLabel = activePanel < 3 ? "Tiếp tục >" : "Vào Màn 1!";
        drawActionButton(g, nextBtn, nextLabel, true, pointer);
        drawActionButton(g, skipBtn, "Bỏ qua >>", false, pointer);
    }

    private static void drawComicPanel(Graphics2D g, Rectangle box, int index,
                                       boolean unlocked, boolean current, int animTick) {
        // White comic gutter + clipped panel interior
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

            switch (index) {
                case 0 -> drawPanel1Peace(p, box.width, box.height, animTick);
                case 1 -> drawPanel2Kidnap(p, box.width, box.height, animTick);
                case 2 -> drawPanel3Assemble(p, box.width, box.height, animTick);
                case 3 -> drawPanel4Tactics(p, box.width, box.height, animTick);
                default -> { }
            }

            // Comic caption strip at bottom of panel
            p.setColor(new Color(22, 18, 24, 215));
            p.fillRect(0, box.height - 30, box.width, 30);
            p.setColor(GOLD);
            p.setFont(new Font("Segoe UI", Font.BOLD, 10));
            p.drawString(PANEL_CAPTIONS[index], 8, box.height - 11);
        } finally {
            p.dispose();
        }

        // Bold border for active panel
        g.setColor(current ? GOLD : new Color(30, 22, 20));
        g.setStroke(new BasicStroke(current ? 3.2f : 2.2f));
        g.drawRoundRect(box.x - 1, box.y - 1, box.width + 2, box.height + 2, 8, 8);
    }

    private static void drawPanel1Peace(Graphics2D g, int w, int h, int tick) {
        g.setPaint(new GradientPaint(0, 0, new Color(112, 192, 246), 0, h - 40, new Color(214, 238, 255)));
        g.fillRect(0, 0, w, h);
        // Sun
        g.setColor(new Color(255, 224, 96, 130));
        g.fillOval(282, 12, 54, 54);
        g.setColor(new Color(255, 228, 102));
        g.fillOval(292, 22, 34, 34);
        // Castle silhouette
        g.setColor(new Color(196, 204, 220));
        g.fillRect(34, 48, 70, 82);
        g.fillRect(24, 36, 22, 94);
        g.fillRect(92, 36, 22, 94);
        g.setColor(new Color(92, 138, 210));
        g.fillPolygon(new int[] {20, 35, 50}, new int[] {36, 16, 36}, 3);
        g.fillPolygon(new int[] {88, 103, 118}, new int[] {36, 16, 36}, 3);
        // Meadow
        g.setColor(new Color(96, 174, 68));
        g.fillRect(0, 118, w, h - 118);
        // Knight & Princess
        HeroRenderer.drawTierIcon(g, 1, 146, 76, 56);
        CharacterArt.drawPrincess(g, 214, 80, 48, 52);
    }

    private static void drawPanel2Kidnap(Graphics2D g, int w, int h, int tick) {
        g.setPaint(new GradientPaint(0, 0, new Color(36, 18, 48), 0, h, new Color(86, 24, 46)));
        g.fillRect(0, 0, w, h);
        // Lightning bolt
        g.setColor(new Color(255, 230, 120, 190));
        g.setStroke(new BasicStroke(2.5f));
        g.drawPolyline(new int[] {72, 58, 76, 60}, new int[] {10, 42, 46, 82}, 4);
        // Dark Fortress silhouette on right
        g.setColor(new Color(26, 18, 34));
        g.fillRect(256, 34, 96, 120);
        g.fillPolygon(new int[] {254, 272, 290}, new int[] {34, 10, 34}, 3);
        g.fillPolygon(new int[] {318, 336, 354}, new int[] {34, 10, 34}, 3);
        // Comic action burst
        g.setColor(new Color(235, 76, 82));
        g.fillRoundRect(16, 14, 98, 24, 12, 12);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g.drawString("TẬP KÍCH!!", 28, 30);
        // Demon Lord + captured Princess
        int floatY = (int) Math.round(Math.sin(tick * 0.12) * 3);
        CharacterArt.drawDemonLord(g, 116, 46 + floatY, 72, 78, true, tick);
        CharacterArt.drawPrincessCage(g, 198, 60 + floatY, 50, 62, false, tick);
    }

    private static void drawPanel3Assemble(Graphics2D g, int w, int h, int tick) {
        g.setPaint(new GradientPaint(0, 0, new Color(48, 64, 104), 0, h, new Color(148, 92, 68)));
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(74, 124, 58));
        g.fillRect(0, 116, w, h - 116);
        // Four heroes lined up
        HeroRenderer.drawTierIcon(g, 1, 46, 72, 62);
        HeroRenderer.drawCardPortrait(g, "WARRIOR", 122, 78, 54);
        HeroRenderer.drawCardPortrait(g, "ARCHER", 188, 78, 54);
        HeroRenderer.drawCardPortrait(g, "MAGE", 254, 72, 60);
        // Speech bubble
        g.setColor(Color.WHITE);
        g.fillRoundRect(112, 16, 178, 28, 12, 12);
        g.setColor(new Color(30, 22, 20));
        g.setStroke(new BasicStroke(1.5f));
        g.drawRoundRect(112, 16, 178, 28, 12, 12);
        g.setFont(new Font("Segoe UI", Font.BOLD, 11));
        g.drawString("Lên đường giải cứu Công chúa!", 120, 34);
    }

    private static void drawPanel4Tactics(Graphics2D g, int w, int h, int tick) {
        g.setPaint(new GradientPaint(0, 0, new Color(56, 86, 48), 0, h, new Color(40, 68, 36)));
        g.fillRect(0, 0, w, h);
        // Mini grid lines
        g.setColor(new Color(255, 255, 255, 36));
        for (int gx = 20; gx < w; gx += 58) g.drawLine(gx, 16, gx, 144);
        for (int gy = 16; gy <= 144; gy += 42) g.drawLine(20, gy, w - 20, gy);
        // Heroes & projectiles & coin
        HeroRenderer.drawCardPortrait(g, "MAGE", 34, 44, 52);
        HeroRenderer.drawCardPortrait(g, "ARCHER", 98, 84, 50);
        HeroRenderer.drawTierIcon(g, 2, 164, 58, 56);
        // Gold coin icon
        g.setColor(new Color(252, 206, 64));
        g.fillOval(244, 96, 22, 22);
        g.setColor(new Color(120, 74, 12));
        g.setFont(new Font("Segoe UI", Font.BOLD, 10));
        g.drawString("+2", 248, 111);
        // Frost orb & arrow streaks
        g.setColor(new Color(110, 218, 255));
        g.fillOval(120, 62, 12, 12);
        g.setColor(new Color(234, 197, 108));
        g.fillRect(160, 106, 22, 3);
        // Enemy goblin preview on right
        g.setColor(new Color(102, 174, 98));
        g.fillRoundRect(292, 66, 36, 44, 12, 12);
        g.setColor(new Color(224, 88, 92));
        g.fillOval(302, 76, 6, 6);
        g.fillOval(314, 76, 6, 6);
    }

    public static void drawDialogueOverlay(Graphics2D g, GameWorld world, Rectangle nextBtn, Point pointer) {
        CampaignStage.DialogueLine line = world.getCurrentDialogue();
        if (line == null) return;

        // Subtle dim over battlefield
        g.setColor(new Color(10, 10, 16, 130));
        g.fillRect(40, 120, 720, 400);

        // Dialogue box anchored near bottom of battlefield
        int bx = 56, by = 374, bw = 688, bh = 136;
        g.setColor(new Color(34, 25, 22, 246));
        g.fillRoundRect(bx, by, bw, bh, 16, 16);
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(2.2f));
        g.drawRoundRect(bx, by, bw, bh, 16, 16);

        // Portrait box
        g.setColor(new Color(54, 40, 32));
        g.fillRoundRect(bx + 14, by + 16, 96, 104, 12, 12);
        g.setColor(new Color(138, 104, 62));
        g.setStroke(new BasicStroke(1.6f));
        g.drawRoundRect(bx + 14, by + 16, 96, 104, 12, 12);
        CharacterArt.drawSpeakerPortrait(g, line.speakerKey(), bx + 22, by + 24, 80);

        // Speaker name pill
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

        // Wrapped dialogue text
        g.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        g.setColor(TEXT);
        List<String> lines = wrapText("\"" + line.text() + "\"", g.getFontMetrics(), bw - 148);
        for (int i = 0; i < Math.min(3, lines.size()); i++) {
            g.drawString(lines.get(i), bx + 126, by + 60 + i * 21);
        }

        // Continue button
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
}
