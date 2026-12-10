package com.regularluigi.entities;

import com.regularluigi.movement.EnemyMovement;

import static com.regularluigi.GameRules.*;

/** Base enemy with shared health, animation, and patrol movement. */
public abstract class Enemy {
    private final EnemyMovement movement;
    private final EnemyType type;
    private int animationTick;
    private int hits;

    Enemy(int left, int right, EnemyType type) {
        this.type = type;
        movement = new EnemyMovement(left, right, type.speed);
        hits = type.hits;
    }

    public static Enemy create(int left, int right, EnemyType type) {
        switch (type) {
            case FLYER: return new Flyer(left, right);
            case CHASER: return new Chaser(left, right);
            default: return new GroundEnemy(left, right, type);
        }
    }

    public EnemyType type() { return type; }

    public double x() { return movement.x(); }
    public int hits() { return hits; }
    public int animationTick() { return animationTick; }
    public boolean facesRight() { return movement.facesRight(); }

    public void stomp() { hits = Math.max(0, hits - 1); }

    public double top() { return FLOOR - ENEMY_H; }

    public double wingOffset() { return 0; }

    public final void move(double playerX, double playerY) {
        animationTick = (animationTick + 1) % 320;
        updatePosition(playerX, playerY);
    }

    protected abstract void updatePosition(double playerX, double playerY);

    protected final void patrol() { movement.patrol(); }

    protected final void pursue(double distance) { movement.pursue(distance); }
}
