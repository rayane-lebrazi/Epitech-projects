package com.regularluigi.entities;

import static com.regularluigi.GameRules.*;

/** Patrols horizontally and oscillates vertically. */
final class Flyer extends Enemy {
    private int flightTick;

    Flyer(int left, int right) { super(left, right, EnemyType.FLYER); }

    @Override public double top() {
        return super.top() - 85 + 19 * Math.sin(flightTick * 0.065);
    }

    @Override public double wingOffset() { return 5 * Math.sin(flightTick * 0.32); }

    @Override protected void updatePosition(double playerX, double playerY) {
        flightTick++;
        super.updatePosition(playerX, playerY);
    }
}
