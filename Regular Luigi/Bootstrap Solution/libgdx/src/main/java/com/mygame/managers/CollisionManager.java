package com.mygame.managers;

import com.badlogic.gdx.Gdx;

/** Logs the start of each continuous collision with the fixed obstacle. */
public final class CollisionManager {
    private boolean touching;

    public void update(boolean hit) {
        if (hit && !touching) Gdx.app.log("Collision", "Player touched the obstacle.");
        touching = hit;
    }
}
