package com.regularluigi.entities;

/** Shared patrol behavior for regular, fast and armored ground enemies. */
final class GroundEnemy extends Enemy {
    GroundEnemy(int left, int right, EnemyType type) {
        super(left, right, type);
    }

    @Override protected void updatePosition(double playerX, double playerY) {
        patrol();
    }
}
