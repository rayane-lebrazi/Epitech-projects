package com.mygame.fx;

/** Moves an enemy horizontally and reverses its direction at the arena edges. */
final class Patrol extends Entity {
    private double speed = 155;
    int health = 3;

    Patrol(double x, double y) {
        super("/enemy.png", x, y);
    }

    @Override void update(double seconds) {
        double next = getPosition().getX() + speed * seconds;
        if (next <= 0 || next >= App.WIDTH - 36) speed = -speed;
        position(Math.max(0, Math.min(App.WIDTH - 36, next)), getPosition().getY());
    }
}
