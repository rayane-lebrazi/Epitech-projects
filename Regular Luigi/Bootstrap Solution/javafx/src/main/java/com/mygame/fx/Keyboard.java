package com.mygame.fx;

import java.util.EnumSet;
import javafx.geometry.Point2D;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;

/** Tracks held movement keys and clears them when the window loses focus. */
final class Keyboard {
    private final EnumSet<KeyCode> pressed = EnumSet.noneOf(KeyCode.class);

    Keyboard(Scene scene) {
        scene.setOnKeyPressed(event -> pressed.add(event.getCode()));
        scene.setOnKeyReleased(event -> pressed.remove(event.getCode()));
        scene.getWindow().focusedProperty().addListener((obs, before, focused) -> {
            if (!focused) pressed.clear();
        });
    }

    Point2D direction() {
        int x = held(KeyCode.D, KeyCode.RIGHT) - held(KeyCode.Q, KeyCode.LEFT);
        int y = held(KeyCode.S, KeyCode.DOWN) - held(KeyCode.Z, KeyCode.UP);
        return new Point2D(x, y).normalize();
    }

    private int held(KeyCode letter, KeyCode arrow) {
        return pressed.contains(letter) || pressed.contains(arrow) ? 1 : 0;
    }
}
