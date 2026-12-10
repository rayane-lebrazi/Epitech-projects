package com.mygame;

import com.badlogic.gdx.Game;

/** Hands rendering and update work to the active screen. */
final class MyFirstLibGDXGame extends Game {
    private final String mode;

    MyFirstLibGDXGame(String mode) { this.mode = mode; }

    @Override public void create() { setScreen(new GameScreen(mode)); }

    @Override public void dispose() {
        if (getScreen() != null) getScreen().dispose();
        super.dispose();
    }
}
