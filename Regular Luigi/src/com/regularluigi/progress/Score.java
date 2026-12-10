package com.regularluigi.progress;

/** Tracks the two objectives that unlock the exit for a stage. */
public final class Score {
    private int gems;
    private boolean defeatedEnemy;

    public int gems() { return gems; }
    public boolean defeatedEnemy() { return defeatedEnemy; }

    public void addGem() { gems++; }
    public void recordDefeat() { defeatedEnemy = true; }

    public boolean exitReady(int gemGoal) {
        return gems == gemGoal && defeatedEnemy;
    }
}
