package managers;

import base.*;
import java.awt.Graphics;
import java.util.List;
import java.util.ArrayList;

public class EntityManager {
    private List<Hero> heroes;
    private List<Monster> monsters;
    private List<Projectile> projectiles;
    private List<GameObject> collectibles;
    private Hero mainCharacter;

    public EntityManager() {
        heroes = new ArrayList<>();
        monsters = new ArrayList<>();
        projectiles = new ArrayList<>();
        collectibles = new ArrayList<>();
    }

    public void setMainCharacter(Hero main) {
        this.mainCharacter = main;
        if(!heroes.contains(main)) {
            heroes.add(main);
        }
    }

    public void addHero(Hero h) { heroes.add(h); }
    public void addMonster(Monster m) { monsters.add(m); }
    public void addProjectiles(Projectile p) { projectiles.add(p); }
    public void addCollectible(GameObject c) { collectibles.add(c); }

    public void update() {
        for (Hero h : heroes) { h.update(); }
        for (Monster m : monsters) { m.update(); }
        for (Projectile p : projectiles) { p.update(); }
        for (GameObject c : collectibles) { c.update(); }

        heroes.removeIf(Entity::isDead);
        monsters.removeIf(Entity::isDead);
        projectiles.removeIf(p -> !p.isActive() || p.getX() > Entity.SCREEN_WIDTH);
    }


    public void draw(Graphics g) {
    }

    public List<Hero> getHeroes() { return heroes; }
    public List<Monster> getMonsters() { return monsters; }
    public List<Projectile> getProjectiles() { return projectiles; }

    public void clearAll() {
        heroes.clear();
        monsters.clear();
        projectiles.clear();
        collectibles.clear();
        mainCharacter = null;
    }
}
