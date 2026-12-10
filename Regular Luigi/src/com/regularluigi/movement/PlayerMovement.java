package com.regularluigi.movement;

import com.regularluigi.collision.CollisionManager;
import com.regularluigi.levels.Platform;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static com.regularluigi.GameRules.*;

/** Position, jump physics, movement boosts, knockback, and landings. */
public final class PlayerMovement {
    private static final double GRAVITY = 0.58;
    private static final double RELEASE_SPEED = -5.2;
    private static final double DIVE_START_SPEED = 8.5;
    private static final double DIVE_GRAVITY = 1.35;
    private static final double TERMINAL_SPEED = 17;
    private static final double DIVE_TERMINAL_SPEED = 24;

    private final CollisionManager collisions = new CollisionManager();
    private double x = 57, y = FLOOR - PLAYER_H, vy, knockback;
    private boolean onGround = true, facingRight = true, jumpRising, airJumpReady;
    private int speedTicks, airJumps, springJumps, knockbackTicks;

    public double x() { return x; }
    public double y() { return y; }
    public double feet() { return y + PLAYER_H; }
    public double verticalSpeed() { return vy; }
    public int speedTicks() { return speedTicks; }
    public int airJumps() { return airJumps; }
    public int springJumps() { return springJumps; }
    public boolean isKnockedBack() { return knockbackTicks > 0; }
    public boolean facesRight() { return facingRight; }

    public Rectangle2D bounds() {
        return new Rectangle2D.Double(x, y, PLAYER_W, PLAYER_H);
    }

    public void place(double x, double y, double verticalSpeed) {
        this.x = x;
        this.y = y;
        vy = verticalSpeed;
    }

    public void move(int direction, boolean jumpRequested, boolean jumpHeld,
            boolean diveHeld, int stageWidth, List<Platform> platforms) {
        if (jumpRequested && knockbackTicks == 0) {
            if (onGround) {
                vy = springJumps > 0 ? -16.3 : -13.4;
                if (springJumps > 0) springJumps--;
                airJumpReady = true;
                jumpRising = true;
            } else if (airJumpReady && airJumps > 0 && !diveHeld) {
                vy = -11.8;
                airJumpReady = false;
                airJumps--;
                jumpRising = true;
            }
        }
        double previousFeet = y + PLAYER_H;
        if (direction != 0) facingRight = direction > 0;
        double horizontal = direction * (speedTicks > 0 ? 6.3 : 4.5);
        if (speedTicks > 0) speedTicks--;
        if (knockbackTicks > 0) {
            horizontal = knockback;
            knockback *= 0.88;
            knockbackTicks--;
        }
        x = Math.max(0, Math.min(stageWidth - PLAYER_W, x + horizontal));

        updateVerticalSpeed(jumpHeld, diveHeld);
        y += vy;
        onGround = false;
        if (vy >= 0) {
            double landing = collisions.landingY(platforms, x, PLAYER_W, previousFeet, feet());
            if (landing < Double.POSITIVE_INFINITY) {
                y = landing - PLAYER_H;
                vy = 0;
                onGround = true;
                jumpRising = false;
            }
        }
    }

    private void updateVerticalSpeed(boolean jumpHeld, boolean diveHeld) {
        boolean diving = !onGround && diveHeld;
        if (diving) {
            vy = Math.max(DIVE_START_SPEED, vy);
            jumpRising = false;
        } else if (jumpRising && !jumpHeld) {
            vy = Math.max(RELEASE_SPEED, vy);
            jumpRising = false;
        }
        vy = Math.min(diving ? DIVE_TERMINAL_SPEED : TERMINAL_SPEED,
                vy + (diving ? DIVE_GRAVITY : GRAVITY));
        if (vy >= 0) jumpRising = false;
    }

    public void knockBackFrom(double enemyX) {
        knockbackTicks = 16;
        knockback = x + PLAYER_W / 2.0 < enemyX + ENEMY_W / 2.0 ? -8.5 : 8.5;
        vy = -6.8;
        jumpRising = false;
        onGround = false;
    }

    public void bounce(double enemyTop) {
        y = enemyTop - PLAYER_H;
        vy = -8.2;
        jumpRising = false;
        onGround = false;
    }

    public void leaveGround() { onGround = false; }

    public void grantSpringJumps() { springJumps = 3; }
    public void grantSpeedBoost() { speedTicks = 330; }
    public void grantAirJumps() { airJumps = 3; }
}
