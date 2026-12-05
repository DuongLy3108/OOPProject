package managers;

import base.Hero;
import base.Monster;
import base.Projectile;

import java.awt.Rectangle;
import java.util.List;

public class CollisionManager {
    public void update(EntityManager entityManager) {
        if (entityManager == null) return;

        List<Hero> heroes = entityManager.getHeroes();
        List<Monster> monsters = entityManager.getMonsters();
        List<Projectile> projectiles = entityManager.getProjectiles();


    }

    private Rectangle getBounds(double x, double y, int width, int height) {
        return new Rectangle((int) x, (int) y, width, height);
    }

    private void checkProjectileVsMonster(List<Projectile> projectiles, List<Monster> monsters) {
        for (Projectile p : projectiles) {
            if (p == null || !p.isActive()) continue;

            Rectangle pBox = getBounds(p.getX(), p.getY(), p.getWidth(), p.getHeight());

            for(Monster m : monsters) {
                if (m == null || m.isDead()) continue;

                Rectangle mBox = getBounds(m.getX(), m.getY(), m.getWidth(), m.getHeight());

                if (pBox.intersects(mBox)) {
                    m.takeDamage(p.getDamage());
                    p.setActive(false);
                    break;
                }
            }
        }
    }

    private void checkMonsterVsHero(List<Monster> monsters, List<Hero> heroes) {
        for (Monster m : monsters) {
            if (m == null || m.isDead()) continue;

            Rectangle mBox = getBounds(m.getX(), m.getY(), m.getWidth(), m.getHeight());
            boolean collidingWithAnyHero = false;

            for (Hero h : heroes) {
                if (h == null || h.isDead()) continue;

                Rectangle hBox = getBounds(h.getX(), h.getY(), h.getWidth(), h.getHeight());

                if (mBox.intersects(hBox)) {
                    collidingWithAnyHero = true;
                    m.setAttacking(true);
                    m.attack(h);
                    break;
                }
            }

            if (!collidingWithAnyHero) {
                m.setAttacking(false);
            }
        }
    }
}
