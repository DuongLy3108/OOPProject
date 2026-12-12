package managers;

import base.Entity;
import base.GameObject;
import base.Hero;
import base.Monster;
import base.Projectile;
import interfaces.ICollectible;
import java.awt.Graphics;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import rendering.VisualEffect;

/** Owns entity lifecycle. All game mutations are performed on the Swing event thread. */
public class EntityManager {
    private final List<Hero> heroes = new ArrayList<>();
    private final List<Monster> monsters = new ArrayList<>();
    private final List<Projectile> projectiles = new ArrayList<>();
    private final List<GameObject> collectibles = new ArrayList<>();
    private final List<VisualEffect> effects = new ArrayList<>();
    private Hero mainCharacter;

    public void setMainCharacter(Hero main) {
        if (main == null) throw new IllegalArgumentException("The main character cannot be null");
        if (mainCharacter != null && mainCharacter != main) heroes.remove(mainCharacter);
        mainCharacter = main;
        addHero(main);
    }

    public Hero getMainCharacter() { return mainCharacter; }

    public void addHero(Hero hero) {
        if (hero != null && !heroes.contains(hero)) heroes.add(hero);
    }

    public void addMonster(Monster monster) {
        if (monster != null && !monsters.contains(monster)) monsters.add(monster);
    }

    public void addProjectiles(Projectile projectile) {
        if (projectile != null && !projectiles.contains(projectile)) projectiles.add(projectile);
    }

    public void addCollectible(GameObject collectible) {
        if (collectible != null && !collectibles.contains(collectible)) collectibles.add(collectible);
    }

    public void addEffect(VisualEffect effect) {
        if (effect != null) effects.add(effect);
    }

    /** Advance each object once. Reward accounting and cleanup follow combat in GameWorld. */
    public void update() {
        for (Hero hero : heroes) if (!hero.isDead()) hero.update();
        for (Monster monster : monsters) if (!monster.isDead()) monster.update();
        for (Projectile projectile : projectiles) if (projectile.isActive()) projectile.update();
        for (GameObject collectible : collectibles) collectible.update();
        for (VisualEffect effect : effects) effect.update();
    }

    public void removeInactive() {
        heroes.removeIf(Entity::isDead);
        monsters.removeIf(Entity::isDead);
        projectiles.removeIf(p -> !p.isActive() || p.getX() > Entity.SCREEN_WIDTH
                || p.getX() + p.getWidth() < 0);
        collectibles.removeIf(c -> c instanceof ICollectible col && col.isCollected());
        effects.removeIf(VisualEffect::isFinished);
    }

    public void draw(Graphics graphics) {
        List<GameObject> visible = new ArrayList<>();
        visible.addAll(collectibles);
        for (Hero hero : heroes) if (!hero.isDead()) visible.add(hero);
        for (Monster monster : monsters) if (!monster.isDead()) visible.add(monster);
        visible.sort(Comparator.comparingInt(object -> object.getY() + object.getHeight()));
        for (GameObject object : visible) object.draw(graphics);
        for (Projectile projectile : projectiles) if (projectile.isActive()) projectile.draw(graphics);
        for (VisualEffect effect : effects) effect.draw(graphics);
    }

    public List<Hero> getHeroes() { return Collections.unmodifiableList(heroes); }
    public List<Monster> getMonsters() { return Collections.unmodifiableList(monsters); }
    public List<Projectile> getProjectiles() { return Collections.unmodifiableList(projectiles); }
    public List<GameObject> getCollectibles() { return Collections.unmodifiableList(collectibles); }

    public void clearAll() {
        heroes.clear();
        monsters.clear();
        projectiles.clear();
        collectibles.clear();
        effects.clear();
        mainCharacter = null;
    }
}
