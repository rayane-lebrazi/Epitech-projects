package com.regularluigi.rendering;

import com.regularluigi.entities.Enemy;
import com.regularluigi.entities.EnemyType;
import com.regularluigi.entities.Player;
import com.regularluigi.levels.Platform;
import com.regularluigi.levels.Stage;
import com.regularluigi.pickups.Pickup;
import com.regularluigi.pickups.PickupType;
import com.regularluigi.progress.Score;
import java.awt.*;

import static com.regularluigi.GameRules.*;
import static com.regularluigi.levels.Stage.STAGE_COUNT;

/** Paints the scenery, stage objects, characters, and HUD in game coordinates. */
public final class WorldRenderer {
    private final ResourcePack resourcePack = new ResourcePack();
    private final EnemySprites enemySprites = new EnemySprites();

    public int cameraX(Stage stage, Player player) {
        return (int) Math.max(0, Math.min(stage.width() - VIEW_WIDTH, player.x() - VIEW_WIDTH * 0.36));
    }

    public void drawTitleBackdrop(Graphics2D g) {
        TrailArtwork.drawBackdrop(g, 0, 0);
    }

    public void drawStage(Graphics2D g, Stage stage, int stageIndex, Player player, Score score, boolean playing) {
        int cameraX = cameraX(stage, player);
        TrailArtwork.drawBackdrop(g, stageIndex, cameraX);
        g.translate(-cameraX, 0);
        drawLevel(g, stage, score, cameraX);
        drawCharacters(g, stage, player, playing, cameraX);
        g.translate(cameraX, 0);
        drawHud(g, stage, stageIndex, player, score);
    }

    public int loadedIconCount() { return resourcePack.iconCount(); }

    public boolean drawEnemySprite(Graphics2D g, Enemy enemy, int x, int y) {
        return enemySprites.draw(g, enemy, x, y);
    }

    private void drawLevel(Graphics2D g, Stage stage, Score score, int cameraX) {
        for (Platform p : stage.platforms()) {
            if (p.right() < cameraX || p.x() > cameraX + VIEW_WIDTH) continue;
            g.setColor(new Color(0x5F4635));
            g.fillRoundRect(p.x(), p.y(), p.width(), p.height(), 10, 10);
            g.setColor(new Color(0x69BE60));
            g.fillRoundRect(p.x(), p.y(), p.width(), 6, 6, 6);
            g.setColor(new Color(0x866444));
            for (int i = p.x() + 12; i + 11 < p.right(); i += 31) {
                g.fillRect(i, p.y() + 10, 11, 2);
            }
        }
        Rectangle exit = stage.exit();
        g.setColor(new Color(0x273349));
        g.fillRoundRect(exit.x, exit.y, exit.width, exit.height, 25, 25);
        g.setColor(new Color(score.exitReady(stage.gemGoal()) ? 0xA0F2C2 : 0x8996AC));
        g.setStroke(new BasicStroke(3));
        g.drawRoundRect(exit.x + 3, exit.y + 3, exit.width - 6, exit.height - 6, 20, 20);
        g.fillOval(exit.x + 34, exit.y + 37, 6, 6);
        for (Pickup pickup : stage.pickups()) {
            if (!pickup.isCollected() && pickup.x() >= cameraX - 15 && pickup.x() <= cameraX + VIEW_WIDTH + 15) {
                drawPickup(g, pickup);
            }
        }
    }

    private void drawPickup(Graphics2D g, Pickup pickup) {
        int px = pickup.x();
        int py = pickup.y();
        if (resourcePack.drawIcon(g, pickup.type(), px - 16, py - 16, 32)) return;
        g.setColor(pickup.type().color);
        if (pickup.type() == PickupType.GEM) {
            int[] xs = {px, px + 11, px, px - 11};
            int[] ys = {py - 13, py, py + 13, py};
            g.fillPolygon(xs, ys, 4);
            g.setColor(new Color(0xFFF0BC));
            g.drawPolygon(xs, ys, 4);
            return;
        }
        g.fillRoundRect(px - 13, py - 13, 26, 26, 10, 10);
        g.setColor(new Color(0x252F45));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
        g.drawString(pickup.type().mark, px - 6, py + 6);
    }

    private void drawCharacters(Graphics2D g, Stage stage, Player player, boolean playing, int cameraX) {
        for (Enemy enemy : stage.enemies()) {
            if (enemy.hits() == 0 || enemy.x() + ENEMY_W < cameraX || enemy.x() > cameraX + VIEW_WIDTH) continue;
            int enemyLeft = (int) enemy.x();
            int top = (int) enemy.top();
            if (enemy.type() == EnemyType.FLYER) {
                g.setColor(new Color(0xAFE6F1));
                int flap = (int) enemy.wingOffset();
                g.fillOval(enemyLeft - 8, top + 10 + flap, 17, 10);
                g.fillOval(enemyLeft + 28, top + 10 + flap, 17, 10);
            }
            if (!drawEnemySprite(g, enemy, enemyLeft, top)) {
                g.setColor(enemy.type().color);
                g.fillRoundRect(enemyLeft, top, ENEMY_W, ENEMY_H, 13, 13);
                g.setColor(new Color(0x422B45));
                int eye = enemy.type() == EnemyType.CHASER ? 14 : 8;
                g.fillOval(enemyLeft + eye, top + 10, 6, 7);
                g.fillOval(enemyLeft + eye + 13, top + 10, 6, 7);
                g.fillRoundRect(enemyLeft + 6, top + 25, 24, 5, 4, 4);
            }
            if (enemy.type() == EnemyType.DASHER || enemy.type() == EnemyType.CHASER) {
                g.setColor(enemy.type().color);
                int trailingEdge = enemy.facesRight() ? enemyLeft - 5 : enemyLeft + ENEMY_W;
                g.fillRect(trailingEdge, top + 19, 5, 2);
            }
            if (enemy.hits() > 1) {
                g.setColor(new Color(0xEFE0FF));
                g.fillRoundRect(enemyLeft + 5, top + 1, 26, 6, 5, 5);
            }
        }
        if (player.invulnerableTicks() > 0 && player.invulnerableTicks() / 5 % 2 == 0 && playing) return;
        int px = (int) player.x();
        int py = (int) player.y();
        if (player.hasShield()) {
            g.setColor(new Color(0x87C9FF));
            g.drawOval(px - 6, py - 4, PLAYER_W + 12, PLAYER_H + 8);
        }
        TrailArtwork.drawHero(g, px, py, PLAYER_W, player.facesRight());
    }

    private void drawHud(Graphics2D g, Stage stage, int stageIndex, Player player, Score score) {
        g.setColor(new Color(0x132F2D));
        g.fillRoundRect(20, 17, VIEW_WIDTH - 40, 65, 19, 19);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        g.setColor(new Color(0xFFF1D7));
        g.drawString("Regular Luigi", 39, 45);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        g.setColor(new Color(0xBDE2CF));
        g.drawString("Stage " + (stageIndex + 1) + " / " + STAGE_COUNT + "    " + stage.name(), 40, 67);
        for (int i = 0; i < MAX_HEARTS; i++) {
            drawHeart(g, 287 + 30 * i, 37, i < player.hearts());
        }
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        g.setColor(new Color(0xFFCC7C));
        g.drawString("Gems " + score.gems() + "/" + stage.gemGoal(), 390, 49);
        g.setColor(new Color(0xDDE7F1));
        g.drawString("Shield " + (player.hasShield() ? "ON" : "-") + "     Spring " + player.springJumps(), 494, 49);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        g.drawString("Dash " + ((player.speedTicks() + 61) / 62) + "s   Air " + player.airJumps(), 659, 49);
        if (!score.defeatedEnemy()) g.drawString("Stomp one", 795, 49);
        g.drawString("P to pause", 857, 49);
        g.setColor(new Color(0x36554C));
        g.fillRoundRect(287, 63, 635, 5, 5, 5);
        g.setColor(new Color(0x81CF72));
        g.fillRoundRect(287, 63, (int) (635 * player.x() / (stage.width() - PLAYER_W)), 5, 5, 5);
        if (player.x() < 120) {
            g.setColor(new Color(0x132F2D));
            g.fillRoundRect(29, 90, 626, 25, 12, 12);
            g.setColor(new Color(0xF2F9E9));
            g.drawString("Tap or hold Space / Up to jump  |  Down / S to dive  |  Collect all gems and stomp an enemy", 40, 107);
        }
    }

    private void drawHeart(Graphics2D g, int x, int y, boolean filled) {
        if (filled && resourcePack.drawIcon(g, PickupType.HEART, x - 3, y - 4, 26)) return;
        g.setColor(new Color(filled ? 0xFA88A1 : 0x47576F));
        g.fillOval(x, y, 12, 12);
        g.fillOval(x + 9, y, 12, 12);
        g.fillPolygon(new int[]{x + 1, x + 20, x + 10},
                new int[]{y + 8, y + 8, y + 19}, 3);
    }

}
