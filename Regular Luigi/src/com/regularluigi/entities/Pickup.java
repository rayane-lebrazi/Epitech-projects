package com.regularluigi.entities;

public final class Pickup {
    public final int x, y;
    public final PickupType type;
    private boolean collected;

    public boolean isCollected() { return collected; }

    public void markCollected() { collected = true; }

    public Pickup(int x, int y, PickupType type) {
        this.x = x;
        this.y = y;
        this.type = type;
    }
}
