package com.mygame.entities;

import com.badlogic.gdx.math.Rectangle;

/** A patrol that reverses when its sprite reaches either horizontal edge. */
public final class Enemy {
    public final Rectangle bounds = new Rectangle(35, 80, 36, 36);
    private float speed = 180;

    public void update(float seconds, float width) {
        float next = bounds.x + speed * seconds;
        float limit = width - bounds.width;
        if (next >= limit || next <= 0) speed = -speed;
        bounds.x = Math.max(0, Math.min(limit, next));
    }
}
