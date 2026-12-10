package com.regularluigi.entities;

import static com.regularluigi.GameRules.*;

/** Base enemy with shared health, animation, and patrol movement. */
public abstract class Enemy {
    private final int left, right;
    private final EnemyType type;
    private double x;
    private double speed;
    private int animationTick;
    private boolean facingRight = true;
    private int hits;

    Enemy(int left, int right, EnemyType type) {
        this.left = left;
        this.right = right;
        this.type = type;
        x = (left + right) / 2.0;
        speed = type.speed;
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

    public double x() { return x; }
    public int hits() { return hits; }
    public int animationTick() { return animationTick; }
    public boolean facesRight() { return facingRight; }

    public void stomp() { hits = Math.max(0, hits - 1); }

    public double top() { return FLOOR - ENEMY_H; }

    public double wingOffset() { return 0; }

    public final void move(double playerX, double playerY) {
        animationTick = (animationTick + 1) % 320;
        updatePosition(playerX, playerY);
    }

    protected abstract void updatePosition(double playerX, double playerY);

    protected final void patrol() {
        facingRight = speed > 0;
        x += speed;
        if (x <= left || x >= right) {
            x = Math.max(left, Math.min(right, x));
            speed = -speed;
        }
    }

    protected final void pursue(double distance) {
        if (distance != 0) facingRight = distance > 0;
        x = Math.max(left, Math.min(right, x + Math.copySign(
                Math.min(type.speed, Math.abs(distance)), distance)));
    }
}
