package com.regularluigi.entities;

import com.regularluigi.levels.Platform;
import com.regularluigi.movement.PlayerMovement;
import com.regularluigi.pickups.PickupType;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static com.regularluigi.GameRules.MAX_HEARTS;

/** Owns the hero's health and shield, and delegates physical movement. */
public final class Player {
    private final PlayerMovement movement = new PlayerMovement();
    private boolean shield;
    private int hearts, invulnerableTicks;

    public Player(int startingHearts) { hearts = startingHearts; }

    public int hearts() { return hearts; }
    public int invulnerableTicks() { return invulnerableTicks; }
    public boolean hasShield() { return shield; }

    public double x() { return movement.x(); }
    public double y() { return movement.y(); }
    public double feet() { return movement.feet(); }
    public double verticalSpeed() { return movement.verticalSpeed(); }
    public boolean facesRight() { return movement.facesRight(); }
    public boolean isKnockedBack() { return movement.isKnockedBack(); }
    public Rectangle2D bounds() { return movement.bounds(); }

    public int speedTicks() { return movement.speedTicks(); }
    public int airJumps() { return movement.airJumps(); }
    public int springJumps() { return movement.springJumps(); }

    public void place(double x, double y, double verticalSpeed) {
        movement.place(x, y, verticalSpeed);
    }

    public void move(int direction, boolean jumpRequested, boolean jumpHeld,
            boolean diveHeld, int stageWidth, List<Platform> platforms) {
        if (invulnerableTicks > 0) invulnerableTicks--;
        movement.move(direction, jumpRequested, jumpHeld, diveHeld, stageWidth, platforms);
    }

    public void takeHit(Enemy enemy) {
        if (shield) shield = false;
        else hearts--;
        if (hearts == 0) return;
        invulnerableTicks = 74;
        movement.knockBackFrom(enemy.x());
    }

    public void bounce(double enemyTop) { movement.bounce(enemyTop); }

    public void fall() {
        hearts = 0;
        movement.leaveGround();
    }

    public void apply(PickupType type) {
        switch (type) {
            case HEART: hearts = Math.min(MAX_HEARTS, hearts + 1); break;
            case SHIELD: shield = true; break;
            case SPRING: movement.grantSpringJumps(); break;
            case SPEED: movement.grantSpeedBoost(); break;
            case DOUBLE_JUMP: movement.grantAirJumps(); break;
            case GEM: throw new IllegalArgumentException("Gems are tracked by the score.");
        }
    }
}
