package com.mygame;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

/** Configures and launches the desktop-only LibGDX exercise project. */
public final class DesktopLauncher {
    public static void main(String[] args) {
        String mode = args.length == 0 ? "--full" : args[0];
        if (!java.util.Arrays.asList("--full", "--blank", "--sprite", "--smoke").contains(mode)) {
            throw new IllegalArgumentException("Use --full, --blank, --sprite or --smoke.");
        }
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("MyFirstLibGDXGame");
        config.setWindowedMode(640, 420);
        config.setResizable(false);
        config.useVsync(true);
        new Lwjgl3Application(new MyFirstLibGDXGame(mode), config);
    }
}
