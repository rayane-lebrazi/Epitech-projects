package com.regularluigi.movement;

/** Keeps enemy patrols and pursuit inside the assigned horizontal territory. */
public final class EnemyMovement {
    private final int left, right;
    private final double pursuitSpeed;
    private double x, speed;
    private boolean facingRight = true;

    public EnemyMovement(int left, int right, double speed) {
        this.left = left;
        this.right = right;
        this.speed = speed;
        pursuitSpeed = speed;
        x = (left + right) / 2.0;
    }

    public double x() { return x; }
    public boolean facesRight() { return facingRight; }

    public void patrol() {
        facingRight = speed > 0;
        x += speed;
        if (x <= left || x >= right) {
            x = Math.max(left, Math.min(right, x));
            speed = -speed;
        }
    }

    public void pursue(double distance) {
        if (distance != 0) facingRight = distance > 0;
        x = Math.max(left, Math.min(right, x + Math.copySign(
                Math.min(pursuitSpeed, Math.abs(distance)), distance)));
    }
}
