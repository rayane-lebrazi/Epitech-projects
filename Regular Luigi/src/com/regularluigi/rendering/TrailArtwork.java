package com.regularluigi.rendering;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

import static com.regularluigi.GameRules.VIEW_HEIGHT;
import static com.regularluigi.GameRules.VIEW_WIDTH;

/** Draws the green trail hero and the scenery behind the playable stage. */
public final class TrailArtwork {
    private static final Color[][] SCENES = {
        palette(0x67BDDC, 0xD6EDD0, 0xFFF0A2, 0x86BCA0, 0x4F927C, 0x347B65, 0x287359),
        palette(0x34466C, 0x7D9DAD, 0xF9E5BB, 0x698A9B, 0x47667D, 0x3D6073, 0x2F5164),
        palette(0x68679C, 0xF1C1BB, 0xFFE7AF, 0xA589A9, 0x656C94, 0x536F88, 0x46647C),
        palette(0x589AA5, 0xD4E8BD, 0xF8EEA9, 0x789F84, 0x4B8569, 0x376D5D, 0x2B6653),
        palette(0x424B6D, 0xE2A884, 0xFFD59C, 0x967B87, 0x62697F, 0x485D75, 0x3C5468)
    };

    private TrailArtwork() {}

    static void drawBackdrop(Graphics2D g, int stageIndex, int cameraX) {
        Color[] scene = SCENES[stageIndex];
        g.setPaint(new GradientPaint(0, 0, scene[0], 0, 440, scene[1]));
        g.fillRect(0, 0, VIEW_WIDTH, VIEW_HEIGHT);
        g.setColor(new Color(scene[2].getRed(), scene[2].getGreen(), scene[2].getBlue(), 85));
        g.fillOval(721, 106, 122, 122);
        g.setColor(scene[2]);
        g.fillOval(736, 121, 92, 92);

        g.setColor(new Color(255, 255, 242, 130));
        int cloudShift = cameraX / 10;
        cloud(g, -25 - cloudShift, 165);
        cloud(g, 287 - cloudShift, 126);
        cloud(g, 552 - cloudShift, 192);
        cloud(g, 876 - cloudShift, 144);
        cloud(g, 1112 - cloudShift, 193);

        hills(g, scene[3], 325, 117, 355, cameraX / 6);
        hills(g, scene[4], 408, 92, 285, cameraX / 4 + 86);

        int treeShift = (cameraX / 3) % 192;
        g.setColor(scene[5]);
        for (int x = -treeShift; x < VIEW_WIDTH + 64; x += 192) {
            tree(g, x + 24, 450, 62);
            tree(g, x + 76, 459, 41);
        }
        hills(g, scene[6], 525, 66, 234, cameraX / 3 + 75);
    }

    private static void cloud(Graphics2D g, int x, int y) {
        g.fillRoundRect(x, y + 12, 144, 20, 20, 20);
        g.fillOval(x + 24, y + 2, 49, 29);
        g.fillOval(x + 54, y - 10, 58, 40);
    }

    private static void hills(Graphics2D g, Color color, int base, int rise, int span, int shift) {
        int start = -Math.floorMod(shift, span);
        Path2D.Double silhouette = new Path2D.Double();
        silhouette.moveTo(start, base);
        int right = start;
        while (right < VIEW_WIDTH) {
            silhouette.curveTo(right + span * 0.26, base - rise,
                    right + span * 0.63, base - rise, right + span, base);
            right += span;
        }
        silhouette.lineTo(right, VIEW_HEIGHT);
        silhouette.lineTo(start, VIEW_HEIGHT);
        silhouette.closePath();
        g.setColor(color);
        g.fill(silhouette);
    }

    private static void tree(Graphics2D g, int x, int base, int height) {
        g.fillRect(x - 3, base - height / 3, 6, height / 3);
        g.fillPolygon(new int[]{x, x - height / 3, x + height / 3},
                new int[]{base - height, base - height / 6, base - height / 6}, 3);
        g.fillPolygon(new int[]{x, x - height / 4, x + height / 4},
                new int[]{base - height - 8, base - height / 2, base - height / 2}, 3);
    }

    public static void drawHero(Graphics2D graphics, int x, int y, int width, boolean facingRight) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(facingRight ? x : x + width, y);
        if (!facingRight) g.scale(-1, 1);

        // Bold contours keep the 30 by 38 pixel silhouette legible while moving.
        g.setColor(new Color(0x172C36));
        g.fillRoundRect(4, 17, 22, 18, 8, 8);
        g.fillRoundRect(7, 5, 19, 17, 8, 8);
        g.fillRoundRect(5, 31, 12, 7, 5, 5);
        g.fillRoundRect(16, 31, 14, 7, 5, 5);
        g.setColor(new Color(0x7A4F38));
        g.fillRoundRect(6, 33, 10, 4, 3, 3);
        g.fillRoundRect(17, 33, 12, 4, 3, 3);

        g.setColor(new Color(0x48A45D));
        g.fillRoundRect(5, 18, 20, 13, 6, 6);
        g.setColor(new Color(0x254967));
        g.fillRoundRect(9, 25, 16, 9, 4, 4);
        g.fillRect(10, 22, 3, 7);
        g.fillRect(19, 22, 3, 7);
        g.setColor(new Color(0xF9CD6A));
        g.fillRect(10, 26, 2, 2);
        g.fillRect(19, 26, 2, 2);
        g.fillRoundRect(7, 19, 17, 5, 4, 4);
        g.setColor(new Color(0xFFF2D8));
        g.fillRoundRect(21, 25, 7, 7, 4, 4);

        g.setColor(new Color(0xE8AE79));
        g.fillRoundRect(12, 9, 13, 11, 6, 6);
        g.fillOval(22, 12, 5, 5);
        g.setColor(new Color(0x674637));
        g.fillRoundRect(8, 10, 6, 8, 4, 4);
        g.setColor(new Color(0x27323B));
        g.fillOval(20, 11, 2, 4);

        g.setColor(new Color(0x174834));
        g.fillRoundRect(5, 1, 21, 12, 7, 7);
        g.fillRoundRect(9, 8, 20, 5, 4, 4);
        g.setColor(new Color(0x53B94F));
        g.fillRoundRect(7, 2, 17, 9, 6, 6);
        g.fillRoundRect(11, 9, 17, 3, 3, 3);
        g.setColor(new Color(0xC5ED83));
        g.fillOval(12, 4, 8, 3);
        g.dispose();
    }

    private static Color[] palette(int sky, int horizon, int sun, int distant, int middle, int trees, int foreground) {
        return new Color[]{new Color(sky), new Color(horizon), new Color(sun), new Color(distant),
                new Color(middle), new Color(trees), new Color(foreground)};
    }
}

