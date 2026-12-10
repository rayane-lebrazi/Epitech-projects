package com.regularluigi.entities;

import static com.regularluigi.GameRules.*;

/** Base enemy with shared health, animation, and patrol movement. */
public class Enemy {
    final int left, right;
    public final EnemyType type;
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
            default: return new Enemy(left, right, type);
        }
    }

    public double x() { return x; }
    public int hits() { return hits; }
    public int animationTick() { return animationTick; }
    public boolean facesRight() { return facingRight; }

    public void stomp() { hits--; }

    public double top() { return FLOOR - ENEMY_H; }

    public double wingOffset() { return 0; }

    public final void move(double playerX, double playerY) {
        animationTick = (animationTick + 1) % 320;
        updatePosition(playerX, playerY);
    }

    protected void updatePosition(double playerX, double playerY) {
        facingRight = speed > 0;
        x += speed;
        if (x <= left || x >= right) {
            x = Math.max(left, Math.min(right, x));
            speed = -speed;
        }
    }

    protected void pursue(double distance) {
        if (distance != 0) facingRight = distance > 0;
        x = Math.max(left, Math.min(right, x + Math.copySign(
                Math.min(type.speed, Math.abs(distance)), distance)));
    }
}
