package managers;

import java.util.List;

/**
 * Authoritative configuration for each story stage (Màn 1, Màn 2, Màn 3),
 * including battlefield theme, wave spawns, and Vietnamese intro/outro dialogues.
 */
public record CampaignStage(
        int stageNumber,
        String title,
        String subtitle,
        Theme theme,
        int startingGold,
        List<WaveSpec> waves,
        boolean hasFinalBoss,
        List<DialogueLine> introDialogues,
        List<DialogueLine> outroDialogues) {

    public enum Theme { FOREST, GATE, DUNGEON }

    public record DialogueLine(String speakerKey, String speakerName, String text) { }

    public record WaveSpec(
            int normalCount,
            int fastCount,
            int miniBossCount,
            int spawnIntervalTicks,
            boolean hugeWave,
            String bannerText) {
        public int totalMonsters() {
            return normalCount + fastCount + miniBossCount;
        }
    }

    public static final int TOTAL_CAMPAIGN_STAGES = 3;

    public static final String INTRO_STORY_TEXT =
            "Vương quốc Ánh Sáng đang yên bình thì Chúa Quỷ bất ngờ tập kích, "
            + "bắt cóc Công chúa về Pháo Đài Bóng Đêm. Bạn vào vai Thủ Lĩnh Hiệp Sĩ "
            + "dẫn theo đội quân tinh nhuệ gồm Chiến Sĩ, Cung Thủ và Pháp Sư lên đường giải cứu nàng. "
            + "Hãy điều khiển Thủ Lĩnh di chuyển linh hoạt và dùng vàng thu được từ quái vật "
            + "để bố trí đội hình chặn đứng quân đoàn bóng tối.";

    public static CampaignStage forStage(int stageNumber) {
        return switch (stageNumber) {
            case 1 -> stage1Forest();
            case 2 -> stage2Gate();
            case 3 -> stage3Dungeon();
            default -> throw new IllegalArgumentException("Unknown campaign stage: " + stageNumber);
        };
    }

    private static CampaignStage stage1Forest() {
        return new CampaignStage(
                1,
                "Màn 1: Bìa Rừng Biên Giới",
                "Làm quen cơ chế & Đội hình",
                Theme.FOREST,
                12,
                List.of(
                        new WaveSpec(4, 0, 0, 135, false, "Đợt 1: Đội tiên phong tiến vào bìa rừng!"),
                        new WaveSpec(4, 1, 0, 115, false, "Đợt 2: Quái vật tăng tốc áp sát!"),
                        new WaveSpec(3, 3, 0, 95, false, "Đợt 3: Quái Tốc Độ xuất hiện ở cuối màn!")
                ),
                false,
                List.of(new DialogueLine(
                        "LEAD",
                        "Thủ Lĩnh",
                        "Quân tiên phong của Chúa Quỷ đã chặn ngay bìa rừng! Chiến Sĩ giữ vững tuyến đầu, Cung Thủ và Pháp Sư yểm trợ phía sau!"
                )),
                List.of(new DialogueLine(
                        "ARCHER",
                        "Cung Thủ",
                        "Bìa rừng đã sạch bóng quái vật! Cổng Pháo Đài Bóng Đêm ngay phía trước rồi!"
                ))
        );
    }

    private static CampaignStage stage2Gate() {
        return new CampaignStage(
                2,
                "Màn 2: Công Phá Cổng Thành",
                "Thử thách chiến thuật & Đợt quái lớn",
                Theme.GATE,
                16,
                List.of(
                        new WaveSpec(4, 2, 0, 95, false, "Đợt 1: Quân thủ thành tràn ra từ cổng sắt!"),
                        new WaveSpec(5, 4, 0, 58, true, "ĐỢT QUÁI LỚN! Dùng Pháp Sư làm chậm chúng!"),
                        new WaveSpec(3, 3, 1, 66, true, "ĐỢT CUỐI: Quái Khổng Lồ giữ chìa khóa xuất hiện!")
                ),
                false,
                List.of(new DialogueLine(
                        "MAGE",
                        "Pháp Sư",
                        "Lượng quái vật tràn ra từ cổng thành quá đông! Hãy để ma thuật băng giá làm chậm bước tiến của chúng!"
                )),
                List.of(new DialogueLine(
                        "WARRIOR",
                        "Chiến Sĩ",
                        "Cổng thành đã sập rồi! Tiếng Công chúa kêu cứu vọng ra từ ngục tối, mau tiến vào trong!"
                ))
        );
    }

    private static CampaignStage stage3Dungeon() {
        return new CampaignStage(
                3,
                "Màn 3: Đại Chiến Ngục Tối – Giải Cứu Công Chúa",
                "Đánh Boss Cuối",
                Theme.DUNGEON,
                20,
                List.of(),
                true,
                List.of(
                        new DialogueLine(
                                "BOSS",
                                "Chúa Quỷ",
                                "Lũ con người ngu ngốc! Các ngươi nghĩ có thể cướp lại Công chúa từ tay ta sao? Lên hết cho ta, nghiền nát chúng!"
                        ),
                        new DialogueLine(
                                "PRINCESS",
                                "Công Chúa",
                                "Cứu ta với các Hiệp sĩ ơi! Hắn có thể triệu hồi quái vật liên tục đấy, hãy cẩn thận!"
                        )
                ),
                List.of(new DialogueLine(
                        "PRINCESS",
                        "Công Chúa",
                        "Cảm ơn ngài Thủ lĩnh và các Hiệp sĩ dũng cảm! Nhờ tài chỉ huy tuyệt vời của ngài, Vương quốc Ánh Sáng đã được bình yên!"
                ))
        );
    }
}
