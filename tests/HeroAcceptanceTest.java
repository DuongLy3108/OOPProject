package tests;

import base.Hero;
import base.Monster;
import core.GamePanel;
import entities.currency.GoldCoin;
import entities.heroes.Archer;
import entities.heroes.LeadKnight;
import entities.heroes.Mage;
import entities.heroes.Warrior;
import entities.monsters.DemonLord;
import entities.monsters.TrainingMonster;
import entities.projectiles.Arrow;
import entities.projectiles.MagicBall;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import managers.CollisionManager;
import managers.EntityManager;
import managers.GameState;
import managers.GameWorld;
import managers.GridManager;

/** Dependency-free behavioral checks, also runnable with the packaged game JAR. */
public final class HeroAcceptanceTest {
    private static int passed;
    private static final List<String> failures = new ArrayList<>();

    private HeroAcceptanceTest() {}

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        SwingUtilities.invokeAndWait(() -> {
            test("one protagonist at startup and after restart", HeroAcceptanceTest::restart);
            test("movement reaches a target without overshoot", HeroAcceptanceTest::movement);
            test("movement respects body bounds", HeroAcceptanceTest::movementBounds);
            test("pause freezes the simulation and rejects commands", HeroAcceptanceTest::pause);
            test("melee damage follows the configured cooldown", HeroAcceptanceTest::meleeCadence);
            test("dead actors and targets cannot consume another attack", HeroAcceptanceTest::deadCombat);
            test("upgrade preserves health ratio and caps at tier three", HeroAcceptanceTest::upgradePolicy);
            test("dead heroes cannot upgrade or revive", HeroAcceptanceTest::deadUpgrade);
            test("upgrade currency is deducted only on success", HeroAcceptanceTest::upgradeEconomy);
            test("main-character death ends play and restart recovers", HeroAcceptanceTest::mainDeath);
            test("placement validates occupancy, bounds and currency", HeroAcceptanceTest::placement);
            test("dead support releases its occupied cell", HeroAcceptanceTest::releaseOccupancy);
            test("ranged damage waits for projectile impact", HeroAcceptanceTest::rangedAttack);
            test("a projectile damages at most one monster", HeroAcceptanceTest::projectileImpact);
            test("melee does not hit a monster in another lane", HeroAcceptanceTest::meleeLane);
            test("one defeated monster awards one reward", HeroAcceptanceTest::killReward);
            test("training waves terminate in victory with rewards counted once", HeroAcceptanceTest::finiteWaves);
            test("input routes movement, purchase and pause commands", HeroAcceptanceTest::inputRouting);
            test("prince movement snaps to grid cell centers", HeroAcceptanceTest::princeGridSnap);
            test("mage matches archer range with higher damage and longer cooldown", HeroAcceptanceTest::mageStatsAndCombat);
            test("mage projectile slows target and deals splash damage", HeroAcceptanceTest::mageFrostSlowAndSplash);
            test("lead knight picks up collectible gold coins", HeroAcceptanceTest::goldCoinPickup);
            test("campaign flows from comic cutscene through stages 1, 2, 3 and boss defeat", HeroAcceptanceTest::campaignFlowAndBoss);
            test("drag-and-drop card places hero onto grid cell", HeroAcceptanceTest::dragAndDropPlacement);
            test("the screen renders headlessly from the classpath", HeroAcceptanceTest::renderSmoke);
            test("campaign cutscene, dialogues, and all 3 stages render cleanly", HeroAcceptanceTest::campaignRenderSmoke);
        });
        if (!failures.isEmpty()) {
            throw new AssertionError(failures.size() + " failed / " + (passed + failures.size())
                    + " checks: " + String.join("; ", failures));
        }
        System.out.println("PASS: " + passed + " acceptance checks");
    }

    private static void restart() {
        GameWorld world = new GameWorld();
        check(world.getEntities().getHeroes().size() == 1, "startup must contain exactly one hero");
        check(world.getLeadKnight().getLevel() == 1, "startup tier");
        check(world.placeWarrior(0, 0), "setup placement");
        world.moveLeadTo(500, 400);
        world.update();
        world.togglePause();
        world.restart();
        check(world.getState() == GameState.PLAYING, "restart must leave pause");
        check(world.getEntities().getHeroes().size() == 1, "restart duplicates protagonist");
        check(world.getEntities().getHeroes().get(0) == world.getLeadKnight(), "main identity");
        check(world.getGold() == 10 && world.getKills() == 0 && world.getTicks() == 0,
                "restart must reset economy and counters");
        check(world.getEntities().getMonsters().isEmpty(), "restart stale enemies");
        check(world.getEntities().getProjectiles().isEmpty(), "restart stale projectiles");
        check(world.getGrid().canPlaceHero(0, 0), "restart stale placement");
    }

    private static void movement() {
        LeadKnight knight = new LeadKnight(100, 150);
        knight.setWorldBounds(new Rectangle(40, 120, 720, 400));
        knight.setMoveTarget(321, 307);
        for (int i = 0; i < 300; i++) knight.update();
        check(!knight.isMoving(), "hero never reaches target");
        int stoppedX = knight.getX();
        int stoppedY = knight.getY();
        check(stoppedX > 100 && stoppedY > 150, "hero did not move toward target");
        // The target is a world point occupied by the final body, independent of anchor choice.
        check(knight.getBounds().contains(321, 307), "final body does not contain its target");
        for (int i = 0; i < 10; i++) knight.update();
        check(knight.getX() == stoppedX && knight.getY() == stoppedY, "target overshoot or jitter");
        knight.setMoveTarget(-100, stoppedY);
        for (int i = 0; i < 300; i++) knight.update();
        check(!knight.isFacingRight(), "leftward movement must update facing");
    }

    private static void movementBounds() {
        Rectangle area = new Rectangle(40, 120, 720, 400);
        LeadKnight knight = new LeadKnight(100, 150);
        knight.setWorldBounds(area);
        for (int[] target : new int[][] {{-1000, -1000}, {2000, 2000}, {-1000, 2000}, {2000, -1000}}) {
            knight.setMoveTarget(target[0], target[1]);
            for (int i = 0; i < 500; i++) {
                knight.update();
                check(area.contains(knight.getBounds()), "sprite body escapes world bounds");
            }
            check(!knight.isMoving(), "clamped target never completes");
        }
    }

    private static void pause() {
        GameWorld world = new GameWorld();
        world.moveLeadTo(550, 400);
        world.togglePause();
        int x = world.getLeadKnight().getX();
        int y = world.getLeadKnight().getY();
        long ticks = world.getTicks();
        int gold = world.getGold();
        for (int i = 0; i < 240; i++) world.update();
        check(world.getTicks() == ticks, "pause advances ticks");
        check(world.getLeadKnight().getX() == x && world.getLeadKnight().getY() == y,
                "pause advances movement");
        check(!world.placeWarrior(0, 0) && !world.upgradeLead(), "pause accepts economy commands");
        check(world.getGold() == gold, "pause changes currency");
        world.togglePause();
        world.update();
        check(world.getTicks() == ticks + 1, "resume did not advance exactly once");
        check(world.getLeadKnight().getX() != x || world.getLeadKnight().getY() != y,
                "resume loses pending movement");
    }

    private static void meleeCadence() {
        Warrior warrior = new Warrior(200, 200);
        Monster target = TrainingMonster.giant(250, 200);
        int hp = target.getHp();
        check(warrior.tryAttack(target), "first attack should be ready");
        check(target.getHp() == hp - warrior.getDamage(), "wrong first-hit damage");
        check(!warrior.tryAttack(target), "same-tick double hit");
        int cooldown = (int) warrior.getCooldown();
        check(cooldown > 1, "cooldown must allow a measurable cadence");
        for (int tick = 1; tick < cooldown; tick++) {
            warrior.update();
            check(!warrior.tryAttack(target), "attack fired early at tick " + tick);
        }
        warrior.update();
        check(warrior.tryAttack(target), "attack unavailable at configured cooldown");
        check(target.getHp() == hp - 2 * warrior.getDamage(), "damage should occur once per attack");
    }

    private static void deadCombat() {
        Warrior warrior = new Warrior(200, 200);
        Monster dead = new TrainingMonster(250, 200, false);
        dead.takeDamage(dead.getMaxHp());
        check(!warrior.tryAttack(dead) && !warrior.tryAttack(null), "invalid target accepted");
        Monster live = new TrainingMonster(250, 200, false);
        check(warrior.tryAttack(live), "invalid target consumed the ready cooldown");
        warrior.takeDamage(warrior.getMaxHp());
        int hp = live.getHp();
        for (int i = 0; i < 500; i++) warrior.update();
        check(!warrior.tryAttack(live) && live.getHp() == hp, "dead actor attacked");
    }

    private static void upgradePolicy() {
        LeadKnight knight = new LeadKnight(100, 150);
        knight.takeDamage(knight.getMaxHp() / 2);
        int oldHp = knight.getHp();
        int oldMax = knight.getMaxHp();
        int oldDamage = knight.getDamage();
        knight.upgradeLevel();
        check(knight.getLevel() == 2, "tier 1->2");
        int expectedHp = Math.max(1, (int) Math.round((double) oldHp * knight.getMaxHp() / oldMax));
        check(knight.getHp() == expectedHp, "upgrade did not preserve HP ratio");
        check(knight.getDamage() > oldDamage, "upgrade did not improve combat stats");
        knight.upgradeLevel();
        int max = knight.getMaxHp();
        int damage = knight.getDamage();
        int hp = knight.getHp();
        knight.upgradeLevel();
        check(knight.getLevel() == 3 && !knight.canUpgrade(), "upgrade exceeds tier cap");
        check(knight.getMaxHp() == max && knight.getDamage() == damage && knight.getHp() == hp,
                "rejected max-tier upgrade changes stats");
    }

    private static void deadUpgrade() {
        LeadKnight knight = new LeadKnight(100, 150);
        knight.takeDamage(knight.getMaxHp());
        knight.upgradeLevel();
        check(knight.isDead() && knight.getHp() == 0 && knight.getLevel() == 1,
                "upgrade revives a dead protagonist");
    }

    private static void upgradeEconomy() {
        GameWorld world = new GameWorld();
        int cost = world.getLeadKnight().nextUpgradeCost();
        check(world.upgradeLead(), "funded tier-two upgrade failed");
        check(world.getGold() == 10 - cost && world.getLeadKnight().getLevel() == 2,
                "successful upgrade is not atomic");
        int hp = world.getLeadKnight().getHp();
        int gold = world.getGold();
        check(!world.upgradeLead(), "unfunded tier-three upgrade succeeded");
        check(world.getGold() == gold && world.getLeadKnight().getLevel() == 2
                && world.getLeadKnight().getHp() == hp, "failed upgrade mutated game state");
        world.getLeadKnight().upgradeLevel();
        check(!world.upgradeLead() && world.getGold() == gold && world.getLeadKnight().getLevel() == 3,
                "max-tier world upgrade charged currency or changed tier");
    }

    private static void mainDeath() {
        GameWorld world = new GameWorld();
        world.getLeadKnight().takeDamage(world.getLeadKnight().getMaxHp());
        world.update();
        check(world.getState() == GameState.GAME_OVER, "main death did not end play");
        long ticks = world.getTicks();
        int gold = world.getGold();
        for (int i = 0; i < 20; i++) world.update();
        check(world.getTicks() == ticks, "game over advances simulation");
        check(!world.upgradeLead() && !world.placeWarrior(0, 0) && world.getGold() == gold,
                "game over accepts purchase or upgrade");
        world.restart();
        check(!world.getLeadKnight().isDead() && world.getState() == GameState.PLAYING,
                "restart did not recover from main death");
    }

    private static void placement() {
        GameWorld world = new GameWorld();
        check(!world.placeWarrior(-1, 0) && !world.placeWarrior(0, -1)
                && !world.placeWarrior(GridManager.ROWS, 0)
                && !world.placeWarrior(0, GridManager.COLS), "outside placement accepted");
        check(world.getGold() == 10, "invalid placement charged gold");
        world.getGrid().setBlockedCell(1, 1, true);
        check(!world.placeWarrior(1, 1), "blocked placement accepted");
        check(world.placeWarrior(0, 0), "valid warrior placement failed");
        int gold = world.getGold();
        check(!world.placeWarrior(0, 0) && world.getGold() == gold,
                "occupied placement charges currency");
        check(world.placeArcher(0, 1), "valid archer placement failed");
        gold = world.getGold();
        int count = world.getEntities().getHeroes().size();
        check(!world.placeWarrior(0, 2), "insufficient gold placement accepted");
        check(world.getGold() == gold && world.getEntities().getHeroes().size() == count,
                "rejected purchase changes entity count or currency");
    }

    private static void releaseOccupancy() {
        GameWorld world = new GameWorld();
        check(world.placeWarrior(0, 0), "setup placement");
        Hero support = world.getGrid().getHeroAt(0, 0);
        support.takeDamage(support.getMaxHp());
        world.update();
        check(world.getGrid().canPlaceHero(0, 0), "dead hero blocks its cell");
        check(!world.getEntities().getHeroes().contains(support), "dead hero remains active");
        check(world.placeWarrior(0, 0), "freed cell cannot be reused");
    }

    private static void rangedAttack() {
        Archer archer = new Archer(100, 200);
        Monster target = TrainingMonster.giant(500, 200);
        int hp = target.getHp();
        Arrow arrow = archer.fireAt(target);
        check(arrow != null, "first ranged attack failed");
        check(target.getHp() == hp, "ranged attack applied instant damage before impact");
        check(archer.fireAt(target) == null, "ranged attack bypassed cooldown");
        check(arrow.getDamage() == archer.getDamage(), "projectile lost its source damage");
        int x = arrow.getX();
        arrow.update();
        check(arrow.getX() > x, "right-facing arrow does not move forward");
        arrow.deactivate();
        check(!arrow.isActive(), "projectile deactivation ignored");
        arrow.setActive(true);
        check(arrow.isActive(), "projectile active setter ignored");
    }

    private static void projectileImpact() {
        EntityManager entities = new EntityManager();
        Monster first = TrainingMonster.giant(300, 200);
        Monster second = TrainingMonster.giant(300, 200);
        entities.addMonster(first);
        entities.addMonster(second);
        Arrow arrow = new Arrow(300, 200, 7, true);
        entities.addProjectiles(arrow);
        int totalHp = first.getHp() + second.getHp();
        CollisionManager collisions = new CollisionManager();
        collisions.update(entities);
        check(first.getHp() + second.getHp() == totalHp - 7, "arrow damaged zero or multiple targets");
        check(!arrow.isActive(), "arrow remains active after impact");
        collisions.update(entities);
        check(first.getHp() + second.getHp() == totalHp - 7, "inactive arrow damaged another target");
    }

    private static void meleeLane() {
        EntityManager entities = new EntityManager();
        Warrior warrior = new Warrior(200, 200);
        Monster target = new TrainingMonster(200 + warrior.getWidth() + 1, 200 + GridManager.CELL_SIZE, false);
        target.setSpeed(0);
        entities.addHero(warrior);
        entities.addMonster(target);
        int hp = target.getHp();
        new CollisionManager().update(entities);
        check(target.getHp() == hp, "melee crossed lane boundaries");
    }

    private static void killReward() {
        GameWorld world = new GameWorld();
        LeadKnight knight = world.getLeadKnight();
        knight.stopMoving();
        knight.setFacingRight(true);
        Monster target = new TrainingMonster(knight.getX() + knight.getWidth() + 1, knight.getY(), false);
        target.setSpeed(0);
        target.takeDamage(target.getMaxHp() - 1);
        int reward = target.getGoldReward();
        world.getEntities().addMonster(target);
        world.update();
        check(target.isDead() && world.getKills() == 1, "melee kill not registered");
        check(world.getGold() == 10 + reward, "kill reward missing");
        for (int i = 0; i < 5; i++) world.update();
        check(world.getKills() == 1 && world.getGold() == 10 + reward, "dead target awarded twice");
    }

    private static void renderSmoke() throws Exception {
        try (InputStream resource = HeroAcceptanceTest.class.getResourceAsStream("/res/heroes/archer.png")) {
            check(resource != null && ImageIO.read(resource) != null, "classpath image cannot be decoded");
        }
        try (InputStream resource = HeroAcceptanceTest.class.getResourceAsStream("/res/heroes/princess.png")) {
            BufferedImage princessImg = resource == null ? null : ImageIO.read(resource);
            check(princessImg != null && princessImg.getColorModel().hasAlpha(), "princess sprite missing or lacks alpha");
        }
        try (InputStream resource = HeroAcceptanceTest.class.getResourceAsStream("/res/monsters/boss.png")) {
            BufferedImage bossImg = resource == null ? null : ImageIO.read(resource);
            check(bossImg != null && bossImg.getColorModel().hasAlpha(), "boss sprite missing or lacks alpha");
        }
        try (InputStream resource = HeroAcceptanceTest.class.getResourceAsStream("/res/heroes/mage.png")) {
            BufferedImage mageImg = resource == null ? null : ImageIO.read(resource);
            check(mageImg != null && mageImg.getColorModel().hasAlpha(), "mage sprite missing or lacks alpha");
        }
        try (InputStream resource = HeroAcceptanceTest.class.getResourceAsStream("/res/monsters/monsters.png")) {
            BufferedImage monsterAtlas = resource == null ? null : ImageIO.read(resource);
            check(monsterAtlas != null && monsterAtlas.getWidth() >= 3 && monsterAtlas.getColorModel().hasAlpha(),
                    "monster atlas missing or lacks alpha");
        }
        try (InputStream resource = HeroAcceptanceTest.class.getResourceAsStream("/res/heroes/knight-tiers.png")) {
            check(resource != null, "knight atlas is missing from the classpath");
            BufferedImage atlas = ImageIO.read(resource);
            check(atlas != null && atlas.getWidth() >= 3, "knight atlas cannot contain three tiers");
            check(atlas.getColorModel().hasAlpha(), "knight atlas lost its transparent background");
            for (int tier = 0; tier < 3; tier++) {
                boolean visible = false;
                boolean transparent = false;
                int left = tier * atlas.getWidth() / 3;
                int right = (tier + 1) * atlas.getWidth() / 3;
                for (int y = 0; y < atlas.getHeight(); y++) {
                    for (int x = left; x < right; x++) {
                        int alpha = atlas.getRGB(x, y) >>> 24;
                        visible |= alpha > 32;
                        transparent |= alpha == 0;
                    }
                }
                check(visible && transparent, "tier " + (tier + 1) + " is blank or lacks transparent padding");
            }
        }
        GamePanel panel = new GamePanel();
        panel.setSize(panel.getPreferredSize());
        BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            panel.paint(graphics);
        } finally {
            graphics.dispose();
        }
        check((image.getRGB(1, 1) >>> 24) != 0, "screen paint produced no background");
    }

    private static void finiteWaves() {
        GameWorld world = new GameWorld();
        int defeated = 0;
        int rewardTotal = 0;
        for (int tick = 0; tick < 10000 && world.getState() == GameState.PLAYING; tick++) {
            for (Monster monster : world.getEntities().getMonsters()) {
                if (!monster.isDead()) {
                    monster.takeDamage(monster.getMaxHp());
                    defeated++;
                    rewardTotal += monster.getGoldReward();
                }
            }
            world.update();
        }
        check(world.getState() == GameState.VICTORY, "finite training waves never reach victory");
        check(defeated == 12 && world.getKills() == 12, "wave schedule skips or duplicates monsters");
        check(world.getGold() == 10 + rewardTotal + 6, "wave or kill rewards were lost or duplicated");
        int ticks = world.getTicks();
        world.update();
        check(world.getTicks() == ticks, "victory continues the simulation");
    }

    private static void inputRouting() {
        GamePanel panel = new GamePanel();
        GameWorld world = panel.getWorld();
        int x = world.getLeadKnight().getX();
        panel.handleMousePressed(new MouseEvent(panel, MouseEvent.MOUSE_PRESSED, 0, 0,
                500, 350, 1, false, MouseEvent.BUTTON3));
        world.update();
        check(world.getLeadKnight().getX() > x, "right-click did not set the movement target");
        panel.handleKeyPressed(new KeyEvent(panel, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_1, '1'));
        panel.handleMousePressed(new MouseEvent(panel, MouseEvent.MOUSE_PRESSED, 0, 0,
                GridManager.GRID_START_X + GridManager.CELL_SIZE / 2,
                GridManager.GRID_START_Y + GridManager.CELL_SIZE / 2,
                1, false, MouseEvent.BUTTON1));
        check(world.getGrid().getHeroAt(0, 0) instanceof Warrior, "selection and left-click did not place warrior");
        panel.handleKeyPressed(new KeyEvent(panel, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_ESCAPE, (char) 27));
        check(world.getState() == GameState.PAUSED, "Escape did not pause");
        panel.handleKeyPressed(new KeyEvent(panel, KeyEvent.KEY_PRESSED, 0, 0, KeyEvent.VK_R, 'R'));
        check(world.getState() == GameState.PLAYING && world.getEntities().getHeroes().size() == 1,
                "R did not restart cleanly");
    }

    private static void princeGridSnap() {
        GameWorld world = new GameWorld();
        LeadKnight prince = world.getLeadKnight();
        world.moveLeadTo(295, 225); // falls inside row 1, col 3 -> center (320, 240)
        for (int i = 0; i < 300; i++) world.update();
        check(!prince.isMoving(), "prince did not finish snapped movement");
        int expectedCenterX = world.getGrid().getCellCenterX(3);
        int expectedCenterY = world.getGrid().getCellCenterY(1);
        check(prince.getX() + prince.getWidth() / 2 == expectedCenterX
                && prince.getY() + prince.getHeight() / 2 == expectedCenterY,
                "prince did not stop centered inside target grid cell");
    }

    private static void mageStatsAndCombat() {
        Archer archer = new Archer(100, 200);
        Mage mage = new Mage(100, 200);
        check(mage.getReach() == archer.getReach(), "mage range must match archer");
        check(mage.getDamage() > archer.getDamage(), "mage damage must exceed archer");
        check(mage.getCooldown() > archer.getCooldown(), "mage cooldown must be longer than archer");
        Monster target = TrainingMonster.giant(500, 200);
        int hp = target.getHp();
        MagicBall ball = mage.fireAt(target);
        check(ball != null && target.getHp() == hp, "mage projectile failed or dealt instant damage");
        check(mage.fireAt(target) == null, "mage bypassed cooldown");
        check(ball.getDamage() == mage.getDamage(), "magic ball lost mage damage");
        GameWorld world = new GameWorld();
        check(world.placeMage(1, 1) && world.getGrid().getHeroAt(1, 1) instanceof Mage,
                "world failed to place mage");
    }

    private static void dragAndDropPlacement() {
        GamePanel panel = new GamePanel();
        GameWorld world = panel.getWorld();
        // Press on Mage card (x=350, y=50), drag to cell (2, 2), release
        panel.handleMousePressed(new MouseEvent(panel, MouseEvent.MOUSE_PRESSED, 0, 0,
                350, 50, 1, false, MouseEvent.BUTTON1));
        int dropX = GridManager.GRID_START_X + 2 * GridManager.CELL_SIZE + 40;
        int dropY = GridManager.GRID_START_Y + 2 * GridManager.CELL_SIZE + 40;
        panel.handleMouseDragged(new MouseEvent(panel, MouseEvent.MOUSE_DRAGGED, 0, 0,
                dropX, dropY, 1, false, MouseEvent.BUTTON1));
        panel.handleMouseReleased(new MouseEvent(panel, MouseEvent.MOUSE_RELEASED, 0, 0,
                dropX, dropY, 1, false, MouseEvent.BUTTON1));
        check(world.getGrid().getHeroAt(2, 2) instanceof Mage, "drag-and-drop did not deploy Mage");
    }

    private static void mageFrostSlowAndSplash() {
        EntityManager entities = new EntityManager();
        Monster primary = TrainingMonster.giant(400, 200);
        Monster nearby = TrainingMonster.giant(430, 220);
        Monster far = TrainingMonster.giant(700, 200);
        entities.addMonster(primary);
        entities.addMonster(nearby);
        entities.addMonster(far);

        MagicBall ball = new MagicBall(400, 205, 25, true);
        entities.addProjectiles(ball);
        int primaryHp = primary.getHp();
        int nearbyHp = nearby.getHp();
        int farHp = far.getHp();

        new CollisionManager().update(entities);
        check(!ball.isActive(), "magic ball must deactivate on hit");
        check(primary.getHp() == primaryHp - 25, "primary target did not take full mage damage");
        check(nearby.getHp() == nearbyHp - ball.getSplashDamage(), "nearby target did not take splash damage");
        check(far.getHp() == farHp, "far target took out-of-range splash damage");
        check(primary.isSlowed() && nearby.isSlowed() && !far.isSlowed(), "frost slow did not apply within splash radius");

        int beforeX = primary.getX();
        for (int t = 0; t < 10; t++) primary.update();
        int slowedDist = beforeX - primary.getX();
        check(slowedDist == 5, "slowed speed-1 monster should move 0.5 px/tick (5 px in 10 ticks), moved " + slowedDist);
    }

    private static void goldCoinPickup() {
        GameWorld world = new GameWorld();
        int startGold = world.getGold();
        LeadKnight knight = world.getLeadKnight();
        GoldCoin coin = new GoldCoin(knight.getX(), knight.getY(), 3);
        world.getEntities().addCollectible(coin);
        world.update();
        check(coin.isCollected(), "gold coin was not collected by lead knight");
        check(world.getGold() == startGold + 3, "gold coin did not award gold");
    }

    private static void campaignFlowAndBoss() {
        GameWorld world = new GameWorld();
        world.startCampaign();
        check(world.getState() == GameState.CUTSCENE, "campaign must start in comic cutscene");
        for (int i = 0; i < GameWorld.CUTSCENE_PANELS; i++) {
            world.advanceCutscene();
        }
        // Should now be Stage 1 intro dialogue (Thủ Lĩnh)
        check(world.getState() == GameState.DIALOGUE && world.getCurrentStage().stageNumber() == 1,
                "cutscene did not transition to Stage 1 intro dialogue");
        check(world.getCurrentDialogue() != null && "LEAD".equals(world.getCurrentDialogue().speakerKey()),
                "Stage 1 intro speaker mismatch");
        world.advanceDialogue();
        check(world.getState() == GameState.PLAYING, "Stage 1 did not enter PLAYING after dialogue");

        // Clear Stage 1 waves
        for (int tick = 0; tick < 8000 && world.getState() == GameState.PLAYING; tick++) {
            for (Monster m : world.getEntities().getMonsters()) {
                if (!m.isDead()) m.takeDamage(m.getMaxHp());
            }
            world.update();
        }
        check(world.getState() == GameState.DIALOGUE && world.isDialogueOutro(),
                "Stage 1 clear did not trigger outro dialogue");
        check("ARCHER".equals(world.getCurrentDialogue().speakerKey()), "Stage 1 outro speaker mismatch");
        world.advanceDialogue();

        // Now Stage 2 intro dialogue (Pháp Sư)
        check(world.getState() == GameState.DIALOGUE && world.getCurrentStage().stageNumber() == 2,
                "Stage 1 outro did not transition to Stage 2");
        check("MAGE".equals(world.getCurrentDialogue().speakerKey()), "Stage 2 intro speaker mismatch");
        world.advanceDialogue();
        check(world.getState() == GameState.PLAYING, "Stage 2 did not start PLAYING");

        boolean sawMiniBoss = false;
        for (int tick = 0; tick < 10000 && world.getState() == GameState.PLAYING; tick++) {
            for (Monster m : world.getEntities().getMonsters()) {
                if (m instanceof TrainingMonster tm && tm.isMiniBoss()) sawMiniBoss = true;
                if (!m.isDead()) m.takeDamage(m.getMaxHp());
            }
            world.update();
        }
        check(sawMiniBoss, "Stage 2 did not spawn the Giant Mini-Boss");
        check(world.getState() == GameState.DIALOGUE && world.isDialogueOutro(),
                "Stage 2 clear did not trigger outro dialogue");
        check("WARRIOR".equals(world.getCurrentDialogue().speakerKey()), "Stage 2 outro speaker mismatch");
        world.advanceDialogue();

        // Now Stage 3 intro dialogues (Chúa Quỷ -> Công Chúa)
        check(world.getState() == GameState.DIALOGUE && world.getCurrentStage().stageNumber() == 3,
                "Stage 2 outro did not transition to Stage 3");
        check("BOSS".equals(world.getCurrentDialogue().speakerKey()), "Stage 3 first speaker must be Demon Lord");
        world.advanceDialogue();
        check("PRINCESS".equals(world.getCurrentDialogue().speakerKey()), "Stage 3 second speaker must be Princess");
        world.advanceDialogue();
        check(world.getState() == GameState.PLAYING && world.getBoss() != null,
                "Stage 3 did not enter PLAYING with DemonLord boss");

        // Verify DemonLord 10-second summon cadence (first summon at 180 ticks, then every 600 ticks)
        DemonLord boss = world.getBoss();
        int initialMonsters = world.getEntities().getMonsters().size();
        for (int t = 0; t < 200; t++) world.update();
        check(world.getEntities().getMonsters().size() > initialMonsters,
                "DemonLord did not summon initial wave of monsters");
        int countAfterFirst = world.getEntities().getMonsters().size();
        for (int t = 0; t < 610; t++) world.update();
        check(world.getEntities().getMonsters().size() > countAfterFirst,
                "DemonLord did not summon again after 10 seconds");

        // Defeat boss -> frees Princess -> final Princess dialogue -> VICTORY
        boss.takeDamage(boss.getMaxHp());
        world.update();
        check(world.isPrincessFreed(), "Princess was not freed when Boss HP reached 0");
        check(world.getState() == GameState.DIALOGUE && world.isDialogueOutro(),
                "Boss defeat did not trigger final Princess dialogue");
        check("PRINCESS".equals(world.getCurrentDialogue().speakerKey()), "Ending speaker must be Princess");
        world.advanceDialogue();
        check(world.getState() == GameState.VICTORY, "Final dialogue did not conclude in VICTORY");
    }

    private static void campaignRenderSmoke() {
        GamePanel panel = new GamePanel();
        panel.setSize(panel.getPreferredSize());
        panel.startCampaign();
        BufferedImage img = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        try {
            // Render Cutscene
            panel.paint(g);
            // Render Stage 1 Dialogue & Stage 1 Battlefield
            panel.getWorld().skipCutscene();
            panel.paint(g);
            panel.getWorld().advanceDialogue();
            panel.paint(g);
            // Render Stage 2 Gate
            panel.getWorld().startStage(2, false);
            panel.paint(g);
            // Render Stage 3 Dungeon + Boss + Princess Cage
            panel.getWorld().startStage(3, false);
            panel.paint(g);
        } finally {
            g.dispose();
        }
    }

    private static void test(String name, Check action) {
        try {
            action.run();
            passed++;
            System.out.println("PASS " + name);
        } catch (Throwable failure) {
            failures.add(name + ": " + failure);
            System.err.println("FAIL " + name + ": " + failure);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    @FunctionalInterface
    private interface Check {
        void run() throws Exception;
    }
}
