package com.regularluigi.combat;

import com.regularluigi.entities.Enemy;
import com.regularluigi.entities.Player;

import static com.regularluigi.GameRules.ENEMY_H;
import static com.regularluigi.GameRules.ENEMY_W;

/** Resolves contact after an enemy moves. The screen handles score and game state. */
public final class CombatResolver {
    public enum Outcome { NONE, ENEMY_DEFEATED, PLAYER_DEFEATED }

    public Outcome resolve(Player player, Enemy enemy, double previousFeet, double previousTop) {
        double enemyTop = enemy.top();
        if (!player.bounds().intersects(enemy.x(), enemyTop, ENEMY_W, ENEMY_H)) {
            return Outcome.NONE;
        }
        if (previousFeet <= previousTop && player.verticalSpeed() >= 0) {
            enemy.stomp();
            player.bounce(enemyTop);
            return enemy.hits() == 0 ? Outcome.ENEMY_DEFEATED : Outcome.NONE;
        }
        if (player.invulnerableTicks() == 0) {
            player.takeHit(enemy);
            if (player.hearts() == 0) return Outcome.PLAYER_DEFEATED;
        }
        return Outcome.NONE;
    }
}
