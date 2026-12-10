package com.regularluigi.entities;

import java.awt.Color;

public enum EnemyType {
    PATROL(1.65, 1, 0xDA7180),
    DASHER(3.10, 1, 0xE7A064),
    ARMORED(1.15, 2, 0xB497E1),
    FLYER(2.05, 1, 0x70CFE9),
    CHASER(3.55, 1, 0xF28B76);

    public final double speed;
    public final int hits;
    public final Color color;

    EnemyType(double speed, int hits, int color) {
        this.speed = speed;
        this.hits = hits;
        this.color = new Color(color);
    }
}
