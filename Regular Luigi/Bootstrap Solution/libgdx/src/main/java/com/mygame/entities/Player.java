package com.mygame.entities;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;

/** Owns the sprite bounds and resolves movement against the obstacle. */
public final class Player {
    public final Rectangle bounds = new Rectangle(302, 192, 36, 36);
    private final Vector2 direction = new Vector2();

    /** Reports contact when either axis attempts to cross the obstacle. */
    public boolean move(int x, int y, float seconds, Rectangle obstacle, float width, float height) {
        direction.set(x, y).nor().scl(190 * seconds);
        float nextX = Math.max(0, Math.min(width - bounds.width, bounds.x + direction.x));
        boolean hitX = false;
        if (bounds.y < obstacle.y + obstacle.height && bounds.y + bounds.height > obstacle.y) {
            float left = obstacle.x - bounds.width;
            float right = obstacle.x + obstacle.width;
            if (direction.x > 0 && bounds.x <= left && nextX >= left) {
                nextX = left;
                hitX = true;
            } else if (direction.x < 0 && bounds.x >= right && nextX <= right) {
                nextX = right;
                hitX = true;
            }
        }
        bounds.x = nextX;

        float nextY = Math.max(0, Math.min(height - bounds.height, bounds.y + direction.y));
        boolean hitY = false;
        if (bounds.x < obstacle.x + obstacle.width && bounds.x + bounds.width > obstacle.x) {
            float bottom = obstacle.y - bounds.height;
            float top = obstacle.y + obstacle.height;
            if (direction.y > 0 && bounds.y <= bottom && nextY >= bottom) {
                nextY = bottom;
                hitY = true;
            } else if (direction.y < 0 && bounds.y >= top && nextY <= top) {
                nextY = top;
                hitY = true;
            }
        }
        bounds.y = nextY;
        return hitX || hitY;
    }
}
