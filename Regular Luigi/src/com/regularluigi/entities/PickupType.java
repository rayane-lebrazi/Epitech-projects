package com.regularluigi.entities;

import java.awt.Color;

public enum PickupType {
    GEM(0xFFCA71, "", "gem"),
    HEART(0xF889A1, "+", "heart"),
    SHIELD(0x87C9FF, "S", "shield"),
    SPRING(0xCBA4FF, "^", "spring"),
    SPEED(0xFFD56E, ">", "speed"),
    DOUBLE_JUMP(0x95F1DE, "2", "double-jump");

    public final Color color;
    public final String mark;

    public final String icon;

    PickupType(int color, String mark, String icon) {
        this.color = new Color(color);
        this.mark = mark;
        this.icon = icon;
    }
}
