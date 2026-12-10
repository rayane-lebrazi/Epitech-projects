package com.regularluigi.managers;

import java.awt.Rectangle;
import java.util.List;

/** Finds the first one-way platform crossed during descent. */
public final class CollisionManager {
    public double landingY(List<Rectangle> platforms, double x,
            double width, double previousFeet, double currentFeet) {
        double landing = Double.POSITIVE_INFINITY;
        for (Rectangle platform : platforms) {
            if (x < platform.getMaxX() && x + width > platform.x
                    && previousFeet <= platform.y && currentFeet >= platform.y) {
                landing = Math.min(landing, platform.y);
            }
        }
        return landing;
    }
}
