package com.regularluigi.entities;

import static com.regularluigi.GameRules.*;

/** Pursues a nearby player within its territory and otherwise patrols. */
final class Chaser extends Enemy {
    Chaser(int left, int right) { super(left, right, EnemyType.CHASER); }

    @Override protected void updatePosition(double playerX, double playerY) {
        double distance = playerX + PLAYER_W / 2.0 - (x() + ENEMY_W / 2.0);
        if (Math.abs(distance) < 250 && playerY + PLAYER_H > FLOOR - 108) {
            pursue(distance);
        } else {
            super.updatePosition(playerX, playerY);
        }
    }
}
