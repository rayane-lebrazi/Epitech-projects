package com.regularluigi.levels;

/** Immutable stage geometry shared by collision checks and drawing. */
public final class Platform {
    private final int x, y, width, height;

    Platform(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public int x() { return x; }
    public int y() { return y; }
    public int width() { return width; }
    public int height() { return height; }
    public int right() { return x + width; }
}
