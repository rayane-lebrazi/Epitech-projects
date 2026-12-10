package com.mygame.fx;

import java.util.Objects;
import javafx.geometry.Point2D;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

/** Base type for a positioned image updated on each simulation tick. */
abstract class Entity {
    protected final Image spriteSheet;
    final ImageView sprite;

    Entity(String asset, double x, double y) {
        spriteSheet = new Image(Objects.requireNonNull(getClass().getResourceAsStream(asset), asset));
        sprite = new ImageView(spriteSheet);
        sprite.setFitWidth(36);
        sprite.setFitHeight(36);
        position(x, y);
    }

    Point2D getPosition() {
        return new Point2D(sprite.getTranslateX(), sprite.getTranslateY());
    }

    void position(double x, double y) {
        sprite.setTranslateX(x);
        sprite.setTranslateY(y);
    }

    abstract void update(double seconds);
}
