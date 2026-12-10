package com.mygame.fx;

import javafx.geometry.Point2D;

/** Moves the player within the arena using a speed measured in pixels per second. */
final class Player extends Entity {
    private final Keyboard keyboard;
    private final double speed = 210;

    Player(Keyboard keyboard, double x, double y) {
        super("/player.png", x, y);
        this.keyboard = keyboard;
    }

    @Override void update(double seconds) {
        Point2D next = getPosition().add(keyboard.direction().multiply(speed * seconds));
        position(Math.max(0, Math.min(App.WIDTH - 36, next.getX())),
                Math.max(48, Math.min(App.HEIGHT - 36, next.getY())));
    }
}
