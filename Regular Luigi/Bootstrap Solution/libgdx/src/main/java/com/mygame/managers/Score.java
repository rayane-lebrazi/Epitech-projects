package com.mygame.managers;

/** Accumulates one score point per elapsed second. */
public final class Score {
    private double elapsed;

    public void update(float seconds) { elapsed += seconds; }

    public int points() { return (int) (elapsed + 0.000001); }
}
