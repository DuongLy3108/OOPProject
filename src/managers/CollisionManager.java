package managers;

import base.Hero;
import base.Monster;
import base.Projectile;
import entities.heroes.Archer;
import entities.heroes.LeadKnight;
import entities.heroes.Mage;
import entities.projectiles.MagicBall;
import java.awt.Rectangle;
import java.util.List;
import rendering.VisualEffect;

/** Selects targets once per simulation tick; entities own their cooldown gate. */
public class CollisionManager {
    public void update(EntityManager entities) {
        if (entities == null) return;
        checkProjectileVsMonster(entities, entities.getProjectiles(), entities.getMonsters());
        checkHeroVsMonster(entities);
        checkMonsterVsHero(entities.getMonsters(), entities.getHeroes());
    }

    private void checkHeroVsMonster(EntityManager entities) {
        for (Hero hero : entities.getHeroes()) {
            if (hero.isDead()) continue;
            Monster target = nearestTarget(hero, entities.getMonsters());
            if (target == null) continue;
            if (hero instanceof LeadKnight) {
                hero.setFacingRight(target.getX() + target.getWidth() / 2 >= hero.getX() + hero.getWidth() / 2);
            }
            if (hero instanceof Archer archer) entities.addProjectiles(archer.fireAt(target));
            else if (hero instanceof Mage mage) entities.addProjectiles(mage.fireAt(target));
            else hero.tryAttack(target);
        }
    }

    private Monster nearestTarget(Hero hero, List<Monster> monsters) {
        Rectangle reach = hero.getAttackRangeBox();
        Monster selected = null;
        double bestDistance = Double.MAX_VALUE;
        for (Monster monster : monsters) {
            if (monster.isDead() || !reach.intersects(monster.getBounds())) continue;
            if (!(hero instanceof LeadKnight) && !sameLane(hero, monster)) continue;
            double dx = monster.getX() + monster.getWidth() / 2.0 - hero.getX() - hero.getWidth() / 2.0;
            double dy = monster.getY() + monster.getHeight() / 2.0 - hero.getY() - hero.getHeight() / 2.0;
            double distance = dx * dx + dy * dy;
            if (distance < bestDistance) {
                bestDistance = distance;
                selected = monster;
            }
        }
        return selected;
    }

    private boolean sameLane(Hero hero, Monster monster) {
        int heroRow = (hero.getY() + hero.getHeight() / 2 - GridManager.GRID_START_Y) / GridManager.CELL_SIZE;
        int monsterRow = (monster.getY() + monster.getHeight() / 2 - GridManager.GRID_START_Y) / GridManager.CELL_SIZE;
        return heroRow == monsterRow;
    }

    private void checkProjectileVsMonster(EntityManager entities, List<Projectile> projectiles, List<Monster> monsters) {
        for (Projectile projectile : projectiles) {
            if (!projectile.isActive()) continue;
            Monster hit = null;
            for (Monster monster : monsters) {
                if (!monster.isDead() && projectile.getBounds().intersects(monster.getBounds())
                        && (hit == null || monster.getX() < hit.getX())) hit = monster;
            }
            if (hit != null) {
                hit.takeDamage(projectile.getDamage());
                if (projectile instanceof MagicBall magicBall) {
                    hit.applySlow(magicBall.getSlowDurationTicks());
                    int impactX = hit.getX() + hit.getWidth() / 2;
                    int impactY = hit.getY() + hit.getHeight() / 2;
                    int radiusSq = magicBall.getSplashRadius() * magicBall.getSplashRadius();
                    int splashDamage = magicBall.getSplashDamage();
                    for (Monster other : monsters) {
                        if (other == hit || other.isDead()) continue;
                        int ox = other.getX() + other.getWidth() / 2;
                        int oy = other.getY() + other.getHeight() / 2;
                        int dx = ox - impactX;
                        int dy = oy - impactY;
                        if (dx * dx + dy * dy <= radiusSq) {
                            other.takeDamage(splashDamage);
                            other.applySlow(magicBall.getSlowDurationTicks());
                        }
                    }
                    entities.addEffect(VisualEffect.frostBurst(impactX, impactY, magicBall.getSplashRadius()));
                }
                projectile.deactivate();
            }
        }
    }

    private void checkMonsterVsHero(List<Monster> monsters, List<Hero> heroes) {
        for (Monster monster : monsters) {
            if (monster.isDead()) continue;
            Hero blocker = null;
            for (Hero hero : heroes) {
                if (hero.isDead() || !monster.getBounds().intersects(hero.getBounds())) continue;
                // When multiple bodies overlap, meet the frontmost unit first.
                if (blocker == null || hero.getX() > blocker.getX()) blocker = hero;
            }
            monster.setAttacking(blocker != null);
            if (blocker != null) monster.tryAttack(blocker);
        }
    }
}
