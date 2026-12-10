package com.regularluigi.menus;

import com.regularluigi.rendering.TrailArtwork;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GradientPaint;

import static com.regularluigi.GameRules.VIEW_HEIGHT;
import static com.regularluigi.GameRules.VIEW_WIDTH;

/** Draws and hit-tests the title screen and the menus shown between game updates. */
public final class GameMenu {
    public enum Choice {
        PLAY("Play"), RESUME("Resume"), RETRY("Retry stage"), CONTINUE("Next stage"),
        REPLAY("Play again"), MAIN_MENU("Main menu");

        final String label;

        Choice(String label) { this.label = label; }
    }

    public enum Page {
        TITLE("Regular Luigi", 0xC9EE9C, Choice.PLAY),
        PAUSE("Paused", 0xC9EE9C, Choice.RESUME, Choice.RETRY, Choice.MAIN_MENU),
        DEFEAT("Game over", 0xF5AD95, Choice.RETRY, Choice.MAIN_MENU),
        STAGE_CLEAR("Stage cleared!", 0xC9EE9C, Choice.CONTINUE, Choice.MAIN_MENU),
        VICTORY("Trail cleared!", 0xF5D181, Choice.REPLAY, Choice.MAIN_MENU);

        final String title;
        final Color accent;
        private final Choice[] actions;

        Page(String title, int accent, Choice... actions) {
            this.title = title;
            this.accent = new Color(accent);
            this.actions = actions;
        }
    }

    private static final Color INK = new Color(0x102B27);
    private static final Color CARD = new Color(0x15382F);
    private static final Color EDGE = new Color(0x477063);
    private static final Color WHITE = new Color(0xF5F8EC);
    private static final Color MUTED = new Color(0xC1DBCB);
    private static final int BUTTON_WIDTH = 410;
    private static final int BUTTON_HEIGHT = 42;
    private static final int BUTTON_STEP = 52;

    private int selected;

    public void reset() { selected = 0; }

    public Choice selected(Page page) { return page.actions[selected]; }

    public void move(Page page, int step) {
        selected = Math.floorMod(selected + step, page.actions.length);
    }

    public Choice selectAt(Page page, double x, double y) {
        int left = buttonX(page);
        int top = buttonY(page);
        if (x < left || x >= left + BUTTON_WIDTH) return null;
        for (int i = 0; i < page.actions.length; i++) {
            int row = top + i * BUTTON_STEP;
            if (y >= row && y < row + BUTTON_HEIGHT) {
                selected = i;
                return page.actions[i];
            }
        }
        return null;
    }

    public void draw(Graphics2D g, Page page, String detail, String stats) {
        if (page == Page.TITLE) {
            drawTitle(g, page);
        } else {
            drawOverlay(g, page, detail, stats);
        }
        drawActions(g, page);
    }

    private void drawTitle(Graphics2D g, Page page) {
        g.setColor(new Color(10, 32, 24, 45));
        g.fillRect(0, 0, VIEW_WIDTH, VIEW_HEIGHT);
        card(g, 58, 68, 476, 407);
        text(g, "Regular Luigi", 91, 164, 52, Font.BOLD, WHITE);
        text(g, "A five-stage platform adventure", 91, 201, 20, Font.PLAIN, MUTED);
        text(g, "Collect every gem and stomp an enemy", 91, 248, 17, Font.PLAIN, WHITE);
        text(g, "to open the exit.", 91, 273, 17, Font.PLAIN, WHITE);

        line(g, 91, 366, 501);
        text(g, "A / D or arrows   Move      Space / Up   Jump", 91, 396, 15, Font.PLAIN, MUTED);
        text(g, "Down / S   Fast-fall      P   Pause      F11   Fullscreen", 91, 422, 15, Font.PLAIN, MUTED);
        text(g, "Enter to play", 91, 451, 14, Font.BOLD, page.accent);

        g.setColor(new Color(244, 249, 218, 112));
        g.fillOval(614, 109, 245, 245);
        g.setColor(new Color(0x609467));
        g.fillOval(605, 395, 260, 28);
        g.setColor(new Color(0x694C37));
        g.fillRoundRect(626, 369, 217, 34, 20, 20);
        g.setColor(new Color(0x80C46C));
        g.fillRoundRect(622, 362, 225, 15, 13, 13);
        Graphics2D hero = (Graphics2D) g.create();
        hero.translate(670, 195);
        hero.scale(4.4, 4.4);
        TrailArtwork.drawHero(hero, 0, 0, 30, true);
        hero.dispose();
    }

    private void drawOverlay(Graphics2D g, Page page, String detail, String stats) {
        g.setPaint(new GradientPaint(0, 0, new Color(8, 24, 22, 118),
                0, VIEW_HEIGHT, new Color(8, 24, 22, 220)));
        g.fillRect(0, 0, VIEW_WIDTH, VIEW_HEIGHT);
        card(g, 222, 79, 516, 383);
        drawMenuIcon(g, page);
        g.setColor(page.accent);
        g.fillRoundRect(275, 113, 42, 4, 4, 4);
        text(g, page.title, 275, 179, 42, Font.BOLD, WHITE);
        text(g, detail, 275, 217, 17, Font.PLAIN, MUTED);
        text(g, stats, 275, 244, 14, Font.BOLD, page.accent);
        text(g, "Up / Down to select   Enter to confirm", 275, 440, 14, Font.PLAIN, MUTED);
    }

    private static void drawMenuIcon(Graphics2D g, Page page) {
        g.setColor(new Color(0x24493F));
        g.fillRoundRect(626, 110, 59, 59, 18, 18);
        g.setColor(page.accent);
        switch (page) {
            case PAUSE:
                g.fillRoundRect(646, 128, 7, 24, 4, 4);
                g.fillRoundRect(659, 128, 7, 24, 4, 4);
                break;
            case DEFEAT:
                g.fillRoundRect(653, 126, 6, 16, 5, 5);
                g.fillOval(653, 145, 6, 6);
                break;
            case STAGE_CLEAR:
                g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawPolyline(new int[]{645, 653, 668}, new int[]{140, 148, 131}, 3);
                break;
            case VICTORY:
                g.drawRoundRect(640, 129, 31, 12, 8, 8);
                g.fillRoundRect(646, 126, 19, 17, 7, 7);
                g.fillRect(653, 142, 5, 7);
                g.fillRoundRect(648, 149, 15, 4, 3, 3);
                break;
            default:
                break;
        }
    }

    private void drawActions(Graphics2D g, Page page) {
        int x = buttonX(page);
        int top = buttonY(page);
        for (int i = 0; i < page.actions.length; i++) {
            int y = top + i * BUTTON_STEP;
            boolean active = i == selected;
            g.setColor(active ? page.accent : new Color(0x25483E));
            g.fillRoundRect(x, y, BUTTON_WIDTH, BUTTON_HEIGHT, 12, 12);
            g.setColor(active ? page.accent : EDGE);
            g.setStroke(new BasicStroke(1));
            g.drawRoundRect(x, y, BUTTON_WIDTH, BUTTON_HEIGHT, 12, 12);
            text(g, page.actions[i].label, x + 17, y + 28, 17, Font.BOLD, active ? INK : WHITE);
            if (active) text(g, "›", x + BUTTON_WIDTH - 27, y + 28, 24, Font.BOLD, INK);
        }
    }

    private static int buttonX(Page page) { return page == Page.TITLE ? 91 : 275; }

    private static int buttonY(Page page) { return page == Page.TITLE ? 300 : 274; }

    private static void card(Graphics2D g, int x, int y, int width, int height) {
        g.setColor(new Color(6, 26, 19, 110));
        g.fillRoundRect(x + 4, y + 8, width, height, 26, 26);
        g.setColor(CARD);
        g.fillRoundRect(x, y, width, height, 26, 26);
        g.setColor(EDGE);
        g.setStroke(new BasicStroke(1));
        g.drawRoundRect(x, y, width, height, 26, 26);
    }

    private static void line(Graphics2D g, int left, int y, int right) {
        g.setColor(EDGE);
        g.drawLine(left, y, right, y);
    }

    private static void text(Graphics2D g, String value, int x, int baseline, int size, int weight, Color color) {
        g.setColor(color);
        g.setFont(new Font(Font.SANS_SERIF, weight, size));
        g.drawString(value, x, baseline);
    }
}

