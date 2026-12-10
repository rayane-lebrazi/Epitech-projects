package com.regularluigi.entities;

public final class Pickup {
    private final int x, y;
    private final PickupType type;
    private boolean collected;

    public int x() { return x; }
    public int y() { return y; }
    public PickupType type() { return type; }

    public boolean isCollected() { return collected; }

    public boolean tryCollect() {
        if (collected) return false;
        collected = true;
        return true;
    }

    public Pickup(int x, int y, PickupType type) {
        this.x = x;
        this.y = y;
        this.type = type;
    }
}
