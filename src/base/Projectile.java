package base;

import interfaces.IMoveable;

public abstract class Projectile extends GameObject implements IMoveable {
    protected int damage;
    protected int speed;
    protected boolean active = true;

    public Projectile (int x, int y, int width, int height, int speed, int damage) {
        super (x, y, width, height);
        this.speed = speed;
        this.damage = Math.max(0, damage);
    }

    @Override
    public void update() { if (active) { move(); } }

    @Override
    public void move() {
        if (active) { this.x += speed; }
    }

    public void deactivate() { this.active = false; }

    public int getDamage() { return damage; }
    public boolean isActive() { return active; }
    public void setActive(boolean isActive) { this.active = isActive; }
}
