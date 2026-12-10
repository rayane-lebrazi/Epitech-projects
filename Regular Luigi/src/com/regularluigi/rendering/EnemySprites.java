package com.regularluigi.rendering;

import com.regularluigi.entities.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.EnumMap;
import javax.imageio.ImageIO;
import static com.regularluigi.GameRules.*;

final class EnemySprites {
    private static final int CELL = 100;
    private static final int FRAMES = 8;
    private final BufferedImage demon = load("demon-walk");
    private final BufferedImage monster = load("monster-walk");

    private static BufferedImage load(String name) {
        try (InputStream input = EnemySprites.class.getResourceAsStream(
                "/assets/tiny-rpg/" + name + ".png")) {
            if (input == null) return null;
            BufferedImage sheet = ImageIO.read(input);
            if (sheet != null && sheet.getWidth() == CELL * FRAMES
                    && sheet.getHeight() == CELL) return sheet;
        } catch (IOException failure) {
            System.err.println("Could not load enemy artwork: " + failure.getMessage());
        }
        return null;
    }

    boolean draw(Graphics2D graphics, Enemy enemy, int left, int top) {
        boolean useDemon = enemy.type() == EnemyType.FLYER
                || enemy.type() == EnemyType.CHASER || enemy.type() == EnemyType.ARMORED;
        BufferedImage sheet = useDemon ? demon : monster;
        if (sheet == null) return false;
        int frameDuration = enemy.type() == EnemyType.DASHER || enemy.type() == EnemyType.CHASER ? 5 : 8;
        int frame = enemy.animationTick() / frameDuration % FRAMES * CELL;
        // A tight crop removes the sheet padding while keeping the feet aligned.
        int cropLeft = useDemon ? 40 : 39;
        int cropTop = useDemon ? 36 : 39;
        int drawWidth = ENEMY_W + 4;
        int drawHeight = useDemon ? 38 : 33;
        int x = left - 2;
        int bottom = top + ENEMY_H;
        Graphics2D pixels = (Graphics2D) graphics.create();
        pixels.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int start = enemy.facesRight() ? x : x + drawWidth;
        int end = enemy.facesRight() ? x + drawWidth : x;
        pixels.drawImage(sheet, start, bottom - drawHeight, end, bottom,
                frame + cropLeft, cropTop, frame + cropLeft + 25, 60, null);
        pixels.dispose();
        return true;
    }
}
