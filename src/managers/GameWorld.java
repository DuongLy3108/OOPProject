package managers;

import base.GameObject;
import base.Hero;
import base.Monster;
import entities.currency.GoldCoin;
import entities.heroes.Archer;
import entities.heroes.LeadKnight;
import entities.heroes.Mage;
import entities.heroes.Warrior;
import entities.monsters.DemonLord;
import entities.monsters.TrainingMonster;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import rendering.VisualEffect;

/**
 * Single authoritative simulation world supporting both the original 3-wave training trial
 * (default constructor for backward-compatible tests) and the 3-stage Kingdom of Light campaign.
 */
public class GameWorld {
    public static final Rectangle PLAY_AREA = new Rectangle(GridManager.GRID_START_X,
            GridManager.GRID_START_Y, GridManager.COLS * GridManager.CELL_SIZE,
            GridManager.ROWS * GridManager.CELL_SIZE);
    public static final int TOTAL_WAVES = 3;
    public static final int STARTING_GOLD = 10;
    public static final int CUTSCENE_PANELS = 4;

    private static final int[] WAVE_SIZE = {3, 4, 5};
    private static final int[] SPAWN_INTERVAL = {150, 120, 105};
    private static final int[] LANES = {2, 1, 3, 0, 4, 2, 1, 3, 0, 4, 2, 2};

    private final EntityManager entities = new EntityManager();
    private final GridManager grid = new GridManager();
    private final CollisionManager collisions = new CollisionManager();
    private final Random random = new Random(42L);

    private LeadKnight leadKnight;
    private GameState state;
    private int gold;
    private int wave;
    private int kills;
    private int totalCampaignKills;
    private int ticks;
    private int spawnedInWave;
    private int normalSpawnedInWave;
    private int fastSpawnedInWave;
    private int spawnTimer;
    private int globalSpawnCount;
    private String notice;

    // Campaign & narrative state
    private boolean campaignMode;
    private CampaignStage currentStage;
    private int cutscenePanel;
    private List<CampaignStage.DialogueLine> activeDialogues = List.of();
    private int dialogueIndex;
    private boolean dialogueOutro;
    private DemonLord boss;
    private boolean princessFreed;
    private int summonCycleCount;
    private String bannerText;
    private int bannerTicks;

    public GameWorld() {
        campaignMode = false;
        restart();
    }

    public void startCampaign() {
        campaignMode = true;
        totalCampaignKills = 0;
        cutscenePanel = 0;
        setupStageWorld(1);
        state = GameState.CUTSCENE;
        notice = "Nhấn Tiếp tục hoặc phím Space để qua khung truyện.";
    }

    public void startStage(int stageNumber, boolean showIntroDialogue) {
        campaignMode = true;
        setupStageWorld(stageNumber);
        if (showIntroDialogue && !currentStage.introDialogues().isEmpty()) {
            state = GameState.DIALOGUE;
            dialogueOutro = false;
            activeDialogues = currentStage.introDialogues();
            dialogueIndex = 0;
            notice = "Nhấn vào hộp thoại hoặc Space để bắt đầu chiến đấu.";
        } else {
            beginActiveStagePlay();
        }
    }

    private void setupStageWorld(int stageNumber) {
        currentStage = CampaignStage.forStage(stageNumber);
        entities.clearAll();
        grid.resetGrid();
        int startX = grid.getCellCenterX(1) - 20;
        int startY = grid.getCellCenterY(2) - 22;
        leadKnight = new LeadKnight(startX, startY);
        leadKnight.setWorldBounds(new Rectangle(PLAY_AREA));
        entities.setMainCharacter(leadKnight);

        gold = currentStage.startingGold();
        wave = 1;
        kills = 0;
        ticks = 0;
        spawnedInWave = 0;
        normalSpawnedInWave = 0;
        fastSpawnedInWave = 0;
        globalSpawnCount = 0;
        spawnTimer = 95;
        boss = null;
        princessFreed = false;
        summonCycleCount = 0;
        bannerText = null;
        bannerTicks = 0;

        if (currentStage.hasFinalBoss()) {
            int bossX = grid.getPixelX(GridManager.COLS - 1) + 8;
            int bossY = grid.getCellCenterY(2) - 36;
            boss = new DemonLord(bossX, bossY);
            entities.addMonster(boss);
        }
    }

    private void beginActiveStagePlay() {
        state = GameState.PLAYING;
        if (currentStage.hasFinalBoss()) {
            showBanner("BOSS CUỐI: CHÚA QUỶ XUẤT HIỆN!", 150);
            notice = "Hạ gục Chúa Quỷ để giải cứu Công chúa! Di chuyển Thủ Lĩnh & đặt đội hình!";
        } else {
            CampaignStage.WaveSpec first = currentStage.waves().get(0);
            showBanner(first.bannerText(), 135);
            notice = "Đặt Chiến Sĩ, Cung Thủ, Pháp Sư và điều khiển Thủ Lĩnh nhặt vàng/bọc lót!";
        }
    }

    public void advanceCutscene() {
        if (state != GameState.CUTSCENE) return;
        if (cutscenePanel < CUTSCENE_PANELS - 1) {
            cutscenePanel++;
        } else {
            startStage(1, true);
        }
    }

    public void skipCutscene() {
        if (state != GameState.CUTSCENE) return;
        startStage(1, true);
    }

    public void advanceDialogue() {
        if (state != GameState.DIALOGUE) return;
        if (dialogueIndex < activeDialogues.size() - 1) {
            dialogueIndex++;
            return;
        }
        if (!dialogueOutro) {
            beginActiveStagePlay();
        } else if (currentStage != null && currentStage.stageNumber() < CampaignStage.TOTAL_CAMPAIGN_STAGES) {
            startStage(currentStage.stageNumber() + 1, true);
        } else {
            state = GameState.VICTORY;
            notice = "Chúc mừng! Bạn đã giải cứu Công chúa và mang lại hòa bình cho Vương quốc Ánh Sáng!";
        }
    }

    public void restart() {
        if (campaignMode && currentStage != null) {
            startStage(currentStage.stageNumber(), false);
            return;
        }
        entities.clearAll();
        grid.resetGrid();
        int startX = grid.getCellCenterX(0) - 20;
        int startY = grid.getCellCenterY(2) - 22;
        leadKnight = new LeadKnight(startX, startY);
        leadKnight.setWorldBounds(new Rectangle(PLAY_AREA));
        entities.setMainCharacter(leadKnight);
        state = GameState.PLAYING;
        gold = STARTING_GOLD;
        wave = 1;
        kills = 0;
        ticks = 0;
        spawnedInWave = 0;
        normalSpawnedInWave = 0;
        fastSpawnedInWave = 0;
        globalSpawnCount = 0;
        spawnTimer = 180;
        boss = null;
        princessFreed = false;
        bannerText = null;
        bannerTicks = 0;
        notice = "Drag unit cards onto grass cells (or press 1/2/3). Right-click or WASD moves the Prince to a cell.";
    }

    public void update() {
        if (state != GameState.PLAYING) return;
        ticks++;
        if (bannerTicks > 0) {
            bannerTicks--;
            if (bannerTicks == 0) bannerText = null;
        }
        spawnEnemies();
        entities.update();
        collisions.update(entities);
        collectGoldCoins();

        for (Monster monster : entities.getMonsters()) {
            if (monster.isDead()) {
                gold += monster.getGoldReward();
                kills++;
                if (campaignMode) {
                    totalCampaignKills++;
                    handleCampaignDrop(monster);
                }
            }
        }
        grid.releaseInactive(entities);
        entities.removeInactive();

        if (leadKnight.isDead()) {
            state = GameState.GAME_OVER;
            notice = campaignMode
                    ? "Thủ Lĩnh đã ngã xuống! Nhấn R để chiến đấu lại màn này."
                    : "Your lead knight has fallen. Press R to try again.";
            return;
        }
        for (Monster monster : entities.getMonsters()) {
            if (monster.getX() <= PLAY_AREA.x) {
                state = GameState.GAME_OVER;
                leadKnight.stopMoving();
                notice = campaignMode
                        ? "Quái vật đã vượt qua phòng tuyến! Nhấn R để thử lại."
                        : "A monster crossed the left defense line. Press R to retry.";
                return;
            }
        }

        evaluateStageCompletion();
    }

    private void collectGoldCoins() {
        if (leadKnight.isDead() || entities.getCollectibles().isEmpty()) return;
        Rectangle pickupBox = leadKnight.getBounds();
        pickupBox.grow(18, 18);
        for (GameObject obj : entities.getCollectibles()) {
            if (obj instanceof GoldCoin coin && !coin.isCollected() && pickupBox.intersects(coin.getBounds())) {
                coin.collect();
                gold += coin.getAmount();
                entities.addEffect(VisualEffect.goldText(coin.getX(), coin.getY(), "+" + coin.getAmount() + "g"));
            }
        }
    }

    private void handleCampaignDrop(Monster monster) {
        int cx = Math.min(PLAY_AREA.x + PLAY_AREA.width - 36, Math.max(PLAY_AREA.x + 12, monster.getX() + 6));
        int cy = Math.min(PLAY_AREA.y + PLAY_AREA.height - 32, Math.max(PLAY_AREA.y + 8, monster.getY() + 10));
        if (monster instanceof TrainingMonster tm && tm.isMiniBoss()) {
            entities.addEffect(new VisualEffect(VisualEffect.Kind.KEY_BURST, cx + 12, cy + 12, 60, 28, null));
            entities.addCollectible(new GoldCoin(cx, cy, 4));
        } else if (!(monster instanceof DemonLord) && kills % 2 == 1) {
            entities.addCollectible(new GoldCoin(cx, cy, 2));
        }
    }

    private void evaluateStageCompletion() {
        if (!campaignMode) {
            if (spawnedInWave == WAVE_SIZE[wave - 1] && entities.getMonsters().isEmpty()) {
                if (wave == TOTAL_WAVES) {
                    state = GameState.VICTORY;
                    leadKnight.stopMoving();
                    notice = "All three training waves defeated. Press R to play again.";
                } else {
                    wave++;
                    spawnedInWave = 0;
                    spawnTimer = 180;
                    gold += 3;
                    notice = "Wave cleared: +3 gold. Prepare for wave " + wave + ".";
                }
            }
            return;
        }

        if (currentStage.hasFinalBoss()) {
            if (boss != null && boss.isDead()) {
                princessFreed = true;
                for (Monster m : entities.getMonsters()) {
                    if (!m.isDead()) {
                        m.takeDamage(m.getMaxHp());
                    }
                }
                entities.removeInactive();
                leadKnight.stopMoving();
                triggerOutroDialogue();
            }
            return;
        }

        CampaignStage.WaveSpec spec = currentStage.waves().get(wave - 1);
        if (spawnedInWave >= spec.totalMonsters() && entities.getMonsters().isEmpty()) {
            if (wave >= currentStage.waves().size()) {
                leadKnight.stopMoving();
                triggerOutroDialogue();
            } else {
                wave++;
                spawnedInWave = 0;
                normalSpawnedInWave = 0;
                fastSpawnedInWave = 0;
                spawnTimer = 150;
                gold += 4;
                CampaignStage.WaveSpec nextSpec = currentStage.waves().get(wave - 1);
                showBanner(nextSpec.bannerText(), 150);
                notice = "Hoàn thành đợt! +4 vàng. Chuẩn bị đối phó đợt " + wave + "!";
            }
        }
    }

    private void triggerOutroDialogue() {
        if (!currentStage.outroDialogues().isEmpty()) {
            state = GameState.DIALOGUE;
            dialogueOutro = true;
            activeDialogues = currentStage.outroDialogues();
            dialogueIndex = 0;
        } else {
            state = GameState.VICTORY;
        }
    }

    private void spawnEnemies() {
        if (!campaignMode) {
            if (spawnedInWave >= WAVE_SIZE[wave - 1]) return;
            if (--spawnTimer > 0) return;
            int row = LANES[globalSpawnCount % LANES.length];
            int y = GridManager.GRID_START_Y + row * GridManager.CELL_SIZE + 16;
            Monster monster;
            if (wave == TOTAL_WAVES && spawnedInWave == WAVE_SIZE[wave - 1] - 1) {
                monster = TrainingMonster.giant(PLAY_AREA.x + PLAY_AREA.width - 54, y - 7);
            } else {
                boolean fast = wave > 1 && spawnedInWave % 2 == 1;
                monster = new TrainingMonster(PLAY_AREA.x + PLAY_AREA.width - 46, y, fast);
            }
            entities.addMonster(monster);
            spawnedInWave++;
            globalSpawnCount++;
            spawnTimer = SPAWN_INTERVAL[wave - 1];
            return;
        }

        if (currentStage.hasFinalBoss()) {
            if (boss != null && boss.pollSummonTriggered()) {
                summonMinionsAroundBoss();
            }
            return;
        }

        CampaignStage.WaveSpec spec = currentStage.waves().get(wave - 1);
        if (spawnedInWave >= spec.totalMonsters()) return;
        if (--spawnTimer > 0) return;

        int row = LANES[globalSpawnCount % LANES.length];
        int y = GridManager.GRID_START_Y + row * GridManager.CELL_SIZE + 16;
        Monster monster;

        if (spec.miniBossCount() > 0 && spawnedInWave == spec.totalMonsters() - 1) {
            int centerRow = 2;
            int mbY = GridManager.GRID_START_Y + centerRow * GridManager.CELL_SIZE + 10;
            monster = TrainingMonster.miniBoss(PLAY_AREA.x + PLAY_AREA.width - 58, mbY);
            showBanner("QUÁI KHỔNG LỒ GIỮ CHÌA KHÓA ĐÃ XUẤT HIỆN!", 150);
            notice = "Dùng Pháp Sư làm chậm Quái Khổng Lồ và dồn sát thương từ Cung Thủ + Thủ Lĩnh!";
        } else {
            boolean spawnFast;
            if (currentStage.stageNumber() == 1) {
                // Stage 1: normal monsters first, fast runners near the end
                spawnFast = normalSpawnedInWave >= spec.normalCount();
            } else {
                // Stage 2+: mix normal and fast monsters
                spawnFast = fastSpawnedInWave < spec.fastCount()
                        && (normalSpawnedInWave >= spec.normalCount() || spawnedInWave % 2 == 1);
            }
            if (spawnFast) fastSpawnedInWave++;
            else normalSpawnedInWave++;
            monster = new TrainingMonster(PLAY_AREA.x + PLAY_AREA.width - 46, y, spawnFast);
        }

        entities.addMonster(monster);
        spawnedInWave++;
        globalSpawnCount++;
        spawnTimer = spec.spawnIntervalTicks();
    }

    private void summonMinionsAroundBoss() {
        summonCycleCount++;
        int count = (summonCycleCount % 2 == 0) ? 3 : 2;
        List<Integer> lanes = new ArrayList<>(List.of(0, 1, 2, 3, 4));
        Collections.shuffle(lanes, random);
        int spawnX = boss.getX() - 42;
        for (int i = 0; i < count; i++) {
            int lane = lanes.get(i);
            int y = GridManager.GRID_START_Y + lane * GridManager.CELL_SIZE + 16;
            boolean fast = (i % 2 == 1);
            entities.addMonster(new TrainingMonster(spawnX, y, fast));
            entities.addEffect(VisualEffect.summonSigil(spawnX + 18, y + 22));
        }
        showBanner("CHÚA QUỶ VUNG TRƯỢNG TRIỆU HỒI QUÁI VẬT!", 120);
        notice = "Chúa Quỷ vừa triệu hồi " + count + " quái vật! Giữ vững đội hình và dồn sát thương vào Boss!";
    }

    private void showBanner(String text, int durationTicks) {
        if (text == null || text.isBlank()) return;
        this.bannerText = text;
        this.bannerTicks = durationTicks;
    }

    public void togglePause() {
        if (state == GameState.PLAYING) state = GameState.PAUSED;
        else if (state == GameState.PAUSED) state = GameState.PLAYING;
    }

    public void moveLeadTo(int x, int y) {
        if (state != GameState.PLAYING || leadKnight.isDead()) return;
        int row = grid.clampRowFromY(y);
        int col = grid.clampColFromX(x);
        moveLeadToCell(row, col);
    }

    public void moveLeadToCell(int row, int col) {
        if (state != GameState.PLAYING || leadKnight.isDead()) return;
        int clampedRow = Math.max(0, Math.min(GridManager.ROWS - 1, row));
        int clampedCol = Math.max(0, Math.min(GridManager.COLS - 1, col));
        if (grid.isBlocked(clampedRow, clampedCol)) {
            notice = campaignMode ? "Ô này bị chặn!" : "That cell is blocked.";
            return;
        }
        leadKnight.setMoveTarget(grid.getCellCenterX(clampedCol), grid.getCellCenterY(clampedRow));
    }

    public void moveLeadByCell(int dRow, int dCol) {
        if (state != GameState.PLAYING || leadKnight.isDead()) return;
        int curRow = grid.clampRowFromY(leadKnight.getTargetCenterY());
        int curCol = grid.clampColFromX(leadKnight.getTargetCenterX());
        moveLeadToCell(curRow + dRow, curCol + dCol);
    }

    public boolean placeWarrior(int row, int col) { return placeSupport(new Warrior(0, 0), row, col); }
    public boolean placeArcher(int row, int col) { return placeSupport(new Archer(0, 0), row, col); }
    public boolean placeMage(int row, int col) { return placeSupport(new Mage(0, 0), row, col); }

    private boolean placeSupport(Hero hero, int row, int col) {
        if (state != GameState.PLAYING) return false;
        if (!grid.canPlaceHero(row, col)) {
            notice = campaignMode ? "Hãy chọn một ô trống trên sân đấu." : "Choose an empty cell inside the battlefield.";
            return false;
        }
        if (gold < hero.getPrice()) {
            notice = campaignMode
                    ? "Không đủ vàng! " + hero.getTypeName() + " cần " + hero.getPrice() + " vàng."
                    : "Not enough gold: " + hero.getTypeName() + " costs " + hero.getPrice() + ".";
            return false;
        }
        if (!grid.placeHero(hero, row, col, entities)) return false;
        gold -= hero.getPrice();
        notice = campaignMode
                ? "Đã triển khai " + hero.getTypeName() + "!"
                : hero.getTypeName() + " deployed. The lead knight can move through allies.";
        return true;
    }

    public boolean upgradeLead() {
        if (state != GameState.PLAYING || leadKnight.isDead()) return false;
        if (!leadKnight.canUpgrade()) {
            notice = campaignMode ? "Thủ Lĩnh đã đạt cấp tối đa (Cấp 3)!" : "Your knight has reached the maximum tier: 3.";
            return false;
        }
        int price = leadKnight.nextUpgradeCost();
        if (gold < price) {
            notice = campaignMode
                    ? "Chưa đủ vàng để nâng cấp (cần " + price + " vàng)."
                    : "Not enough gold: the next knight tier costs " + price + ".";
            return false;
        }
        leadKnight.upgradeLevel();
        gold -= price;
        notice = campaignMode
                ? "Thủ Lĩnh thăng cấp " + leadKnight.getLevel() + "!"
                : "Knight upgraded to tier " + leadKnight.getLevel() + ". Health percentage preserved.";
        return true;
    }

    public EntityManager getEntities() { return entities; }
    public GridManager getGrid() { return grid; }
    public LeadKnight getLeadKnight() { return leadKnight; }
    public GameState getState() { return state; }
    public int getGold() { return gold; }
    public int getWave() { return wave; }
    public int getTotalWaves() {
        return campaignMode && currentStage != null ? Math.max(1, currentStage.waves().size()) : TOTAL_WAVES;
    }
    public int getTotalStageMonsters() {
        if (!campaignMode || currentStage == null) return 12;
        return currentStage.waves().stream().mapToInt(CampaignStage.WaveSpec::totalMonsters).sum();
    }
    public int getFinishedMonstersCount() {
        if (!campaignMode || currentStage == null) {
            int sum = 0;
            for (int i = 0; i < wave - 1; i++) sum += WAVE_SIZE[i];
            return Math.min(12, sum + spawnedInWave);
        }
        int sum = 0;
        for (int i = 0; i < wave - 1 && i < currentStage.waves().size(); i++) {
            sum += currentStage.waves().get(i).totalMonsters();
        }
        return Math.min(getTotalStageMonsters(), sum + spawnedInWave);
    }

    public int getKills() { return kills; }
    public int getTotalCampaignKills() { return totalCampaignKills; }
    public int getTicks() { return ticks; }
    public String getNotice() { return notice; }
    public int getSpawnedInWave() { return spawnedInWave; }
    public boolean isCampaignMode() { return campaignMode; }
    public CampaignStage getCurrentStage() { return currentStage; }
    public int getCutscenePanel() { return cutscenePanel; }
    public CampaignStage.DialogueLine getCurrentDialogue() {
        if (activeDialogues == null || dialogueIndex < 0 || dialogueIndex >= activeDialogues.size()) return null;
        return activeDialogues.get(dialogueIndex);
    }
    public int getDialogueIndex() { return dialogueIndex; }
    public int getDialogueCount() { return activeDialogues == null ? 0 : activeDialogues.size(); }
    public boolean isDialogueOutro() { return dialogueOutro; }
    public DemonLord getBoss() { return boss; }
    public boolean isPrincessFreed() { return princessFreed; }
    public String getBannerText() { return bannerText; }
    public int getBannerTicks() { return bannerTicks; }
}
