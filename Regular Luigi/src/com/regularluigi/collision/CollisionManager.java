package com.regularluigi.collision;

import com.regularluigi.levels.Platform;
import java.util.List;

/** Finds the first one-way platform crossed during descent. */
public final class CollisionManager {
    public double landingY(List<Platform> platforms, double x,
            double width, double previousFeet, double currentFeet) {
        double landing = Double.POSITIVE_INFINITY;
        for (Platform platform : platforms) {
            if (x < platform.right() && x + width > platform.x()
                    && previousFeet <= platform.y() && currentFeet >= platform.y()) {
                landing = Math.min(landing, platform.y());
            }
        }
        return landing;
    }
}
