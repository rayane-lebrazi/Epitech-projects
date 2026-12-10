import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

/** A single-screen platformer with original art drawn in Java. */
public final class AmberTrail extends JPanel {
    private static final int WIDTH = 960;
    private static final int HEIGHT = 540;
    private static final int PLAYER_W = 30;
    private static final int PLAYER_H = 38;
    private static final int ENEMY_W = 36;
    private static final int ENEMY_H = 30;
    private static final Rectangle[] PLATFORMS = {
        new Rectangle(0, 455, 420, 85), new Rectangle(520, 455, 440, 85),
        new Rectangle(157, 377, 113, 16), new Rectangle(292, 325, 110, 16),
        new Rectangle(578, 358, 110, 16), new Rectangle(723, 305, 112, 16)
    };
    private static final Point[] GEMS = {
        new Point(210, 349), new Point(347, 297), new Point(467, 331),
        new Point(627, 330), new Point(778, 277)
    };
    private static final Rectangle EXIT = new Rectangle(871, 385, 54, 70);

    private enum State { PLAYING, DEAD, WON }

    private final boolean[] collected = new boolean[GEMS.length];
    private final Timer timer = new Timer(1000 / 60, event -> {
        tick();
        repaint();
    });
    private double x, y, vy, enemyX, enemySpeed;
    private boolean left, right, jumpHeld, jumpRequested, onGround, facingRight, enemyAlive;
    private int gemCount;
    private State state;

    private AmberTrail() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setFocusable(true);
        bindMove("LEFT", true);
        bindMove("A", true);
        bindMove("RIGHT", false);
        bindMove("D", false);
        bindJump("SPACE");
        bindJump("UP");
        bind("pressed R", this::reset);
        reset();
    }

    private void bindMove(String key, boolean isLeft) {
        bind("pressed " + key, () -> setMovement(isLeft, true));
        bind("released " + key, () -> setMovement(isLeft, false));
    }

    private void setMovement(boolean isLeft, boolean pressed) {
        if (isLeft) left = pressed;
        else right = pressed;
    }

    private void bindJump(String key) {
        bind("pressed " + key, () -> {
            if (!jumpHeld) jumpRequested = true;
            jumpHeld = true;
        });
        bind("released " + key, () -> jumpHeld = false);
    }

    private void bind(String stroke, Runnable task) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(stroke), stroke);
        getActionMap().put(stroke, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) {
                task.run();
            }
        });
    }

    /** Rebuilds the original level and clears all input and progress. */
    private void reset() {
        x = 57;
        y = 455 - PLAYER_H;
        vy = 0;
        enemyX = 648;
        enemySpeed = 1.65;
        onGround = facingRight = enemyAlive = true;
        left = right = jumpHeld = jumpRequested = false;
        java.util.Arrays.fill(collected, false);
        gemCount = 0;
        state = State.PLAYING;
    }

    /** Advances movement, platform contacts, collectibles and the exit by one tick. */
    private void tick() {
        if (state != State.PLAYING) return;
        int direction = (right ? 1 : 0) - (left ? 1 : 0);
        if (direction != 0) facingRight = direction > 0;
        x = Math.max(0, Math.min(WIDTH - PLAYER_W, x + direction * 4.5));
        if (jumpRequested && onGround) vy = -13.4;
        jumpRequested = false;

        double previousFeet = y + PLAYER_H;
        vy = Math.min(17, vy + 0.58);
        y += vy;
        onGround = false;
        if (vy >= 0) {
            for (Rectangle platform : PLATFORMS) {
                if (x < platform.getMaxX() && x + PLAYER_W > platform.x
                        && previousFeet <= platform.y && y + PLAYER_H >= platform.y) {
                    y = platform.y - PLAYER_H;
                    vy = 0;
                    onGround = true;
                }
            }
        }
        if (y > HEIGHT) {
            state = State.DEAD;
            return;
        }

        if (enemyAlive) {
            enemyX += enemySpeed;
            if (enemyX < 608 || enemyX > 815) {
                enemyX = Math.max(608, Math.min(815, enemyX));
                enemySpeed = -enemySpeed;
            }
            double enemyTop = 455 - ENEMY_H;
            if (playerBounds().intersects(enemyX, enemyTop, ENEMY_W, ENEMY_H)) {
                if (previousFeet <= enemyTop && vy >= 0) {
                    enemyAlive = false;
                    y = enemyTop - PLAYER_H;
                    vy = -8;
                    onGround = false;
                } else {
                    state = State.DEAD;
                    return;
                }
            }
        }

        for (int i = 0; i < GEMS.length; i++) {
            Point gem = GEMS[i];
            if (!collected[i] && playerBounds().intersects(gem.x - 12, gem.y - 13, 24, 26)) {
                collected[i] = true;
                gemCount++;
            }
        }
        if (gemCount == GEMS.length && !enemyAlive && playerBounds().intersects(EXIT)) {
            state = State.WON;
        }
    }

    private Rectangle2D playerBounds() {
        return new Rectangle2D.Double(x, y, PLAYER_W, PLAYER_H);
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.scale(getWidth() / (double) WIDTH, getHeight() / (double) HEIGHT);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawLandscape(g);
        drawLevel(g);
        drawCharacters(g);
        drawHud(g);
        if (state != State.PLAYING) drawEnd(g);
        g.dispose();
    }

    private void drawLandscape(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(0x172946), 0, HEIGHT, new Color(0x886076)));
        g.fillRect(0, 0, WIDTH, HEIGHT);
        g.setColor(new Color(0xF5B277));
        g.fillOval(735, 87, 105, 105);
        g.setColor(new Color(0x4A4468));
        g.fillPolygon(new int[]{0, 116, 203, 359, 491, 599, 752, 960, 960, 0},
                new int[]{315, 184, 270, 162, 301, 212, 329, 196, 540, 540}, 10);
        g.setColor(new Color(0x323954));
        g.fillPolygon(new int[]{0, 140, 265, 405, 555, 689, 817, 960, 960, 0},
                new int[]{394, 305, 391, 260, 391, 310, 405, 301, 540, 540}, 10);
        g.setColor(new Color(0x202840));
        g.fillRect(0, 505, WIDTH, 35);
    }

    private void drawLevel(Graphics2D g) {
        for (Rectangle p : PLATFORMS) {
            g.setColor(new Color(0x252F45));
            g.fillRoundRect(p.x, p.y, p.width, p.height, 10, 10);
            g.setColor(new Color(0x68AD99));
            g.fillRoundRect(p.x, p.y, p.width, 6, 6, 6);
            g.setColor(new Color(0x3A485F));
            for (int i = p.x + 12; i + 11 < p.getMaxX(); i += 31) {
                g.fillRect(i, p.y + 10, 11, 2);
            }
        }
        boolean ready = gemCount == GEMS.length && !enemyAlive;
        g.setColor(new Color(0x273349));
        g.fillRoundRect(EXIT.x, EXIT.y, EXIT.width, EXIT.height, 25, 25);
        g.setColor(ready ? new Color(0xA0F2C2) : new Color(0x8996AC));
        g.setStroke(new BasicStroke(3));
        g.drawRoundRect(EXIT.x + 3, EXIT.y + 3, EXIT.width - 6, EXIT.height - 6, 20, 20);
        g.fillOval(EXIT.x + 34, EXIT.y + 37, 6, 6);
        for (int i = 0; i < GEMS.length; i++) {
            if (collected[i]) continue;
            Point gem = GEMS[i];
            int[] xs = {gem.x, gem.x + 11, gem.x, gem.x - 11};
            int[] ys = {gem.y - 13, gem.y, gem.y + 13, gem.y};
            g.setColor(new Color(0xFFCA71));
            g.fillPolygon(xs, ys, 4);
            g.setColor(new Color(0xFFF0BC));
            g.drawPolygon(xs, ys, 4);
            g.drawLine(gem.x, gem.y - 10, gem.x - 5, gem.y);
        }
    }

    private void drawCharacters(Graphics2D g) {
        if (enemyAlive) {
            int enemyLeft = (int) enemyX;
            g.setColor(new Color(0xDA7180));
            g.fillRoundRect(enemyLeft, 425, ENEMY_W, ENEMY_H, 13, 13);
            g.setColor(new Color(0x422B45));
            g.fillOval(enemyLeft + 8, 435, 6, 7);
            g.fillOval(enemyLeft + 22, 435, 6, 7);
            g.fillRoundRect(enemyLeft + 6, 450, 24, 5, 4, 4);
        }
        int px = (int) x;
        int py = (int) y;
        g.setColor(new Color(0x79DDC6));
        g.fillRoundRect(px, py, PLAYER_W, PLAYER_H, 12, 12);
        g.setColor(new Color(0x253449));
        g.fillRoundRect(px + 4, py + 8, 22, 12, 7, 7);
        g.fillRoundRect(px + 2, py + 32, 26, 6, 5, 5);
        g.setColor(new Color(0xFFF0BC));
        g.fillOval(px + (facingRight ? 18 : 8), py + 11, 5, 5);
    }

    private void drawHud(Graphics2D g) {
        g.setColor(new Color(0x162439));
        g.fillRoundRect(20, 20, WIDTH - 40, 62, 22, 22);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        g.setColor(new Color(0xFFF1D7));
        g.drawString("Amber Trail", 39, 58);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        g.setColor(new Color(0xFFCC7C));
        g.drawString("Gems " + gemCount + " / " + GEMS.length, 241, 57);
        g.setColor(new Color(0xDDE7F1));
        g.drawString(enemyAlive ? "Patrol active" : "Patrol defeated", 364, 57);
        g.drawString("A / D or arrows to move    Space to jump    R to restart", 519, 57);
    }

    private void drawEnd(Graphics2D g) {
        g.setColor(new Color(13, 19, 34, 185));
        g.fillRect(0, 0, WIDTH, HEIGHT);
        g.setColor(new Color(0x202F48));
        g.fillRoundRect(305, 195, 350, 140, 25, 25);
        g.setColor(new Color(0xFFF1D7));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 33));
        center(g, state == State.WON ? "Trail cleared!" : "Game over", 252);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 18));
        center(g, "Press R to play again", 296);
    }

    private static void center(Graphics2D g, String text, int baseline) {
        g.drawString(text, (WIDTH - g.getFontMetrics().stringWidth(text)) / 2, baseline);
    }

    private static void check(boolean passed, String test) {
        if (!passed) throw new IllegalStateException(test);
    }

    /** Exercises the level rules without opening a window. */
    private static void verifyGame() {
        AmberTrail game = new AmberTrail();
        game.right = true;
        game.jumpRequested = true;
        for (int i = 0; i < 35; i++) game.tick();
        check(game.gemCount == 1 && game.x > 200, "jump and collection");
        game.reset();
        game.x = 389;
        game.right = true;
        game.jumpRequested = true;
        for (int i = 0; i < 37; i++) game.tick();
        check(game.x >= 520 && game.gemCount == 1 && game.state == State.PLAYING, "pit jump");
        game.reset();
        game.x = game.enemyX;
        game.y = 385;
        game.vy = 8;
        for (int i = 0; i < 3; i++) game.tick();
        check(!game.enemyAlive && game.vy < 0 && game.state == State.PLAYING, "stomp");
        for (Point gem : GEMS) {
            game.x = gem.x - 15;
            game.y = gem.y - 19;
            game.vy = 0;
            game.tick();
        }
        game.x = EXIT.x;
        game.y = 455 - PLAYER_H;
        game.tick();
        check(game.state == State.WON, "gems and cleared patrol unlock exit");
        game.reset();
        game.x = game.enemyX;
        game.tick();
        check(game.state == State.DEAD, "side contact");
        game.reset();
        game.x = 465;
        for (int i = 0; i < 40; i++) game.tick();
        check(game.state == State.DEAD && game.gemCount == 0 && game.enemyAlive, "fall and reset");
        game.setSize(WIDTH, HEIGHT);
        BufferedImage frame = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = frame.createGraphics();
        game.paint(graphics);
        graphics.dispose();
        check(frame.getRGB(0, 0) != frame.getRGB(WIDTH / 2, HEIGHT / 2), "frame renders");
        System.out.println("Amber Trail gameplay tests passed.");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            if (args.length == 1 && "--self-test".equals(args[0])) {
                try {
                    verifyGame();
                    System.exit(0);
                } catch (RuntimeException failure) {
                    failure.printStackTrace();
                    System.exit(1);
                }
            }
            AmberTrail game = new AmberTrail();
            JFrame frame = new JFrame("Amber Trail");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);
            frame.add(game);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.addWindowFocusListener(new java.awt.event.WindowAdapter() {
                @Override public void windowLostFocus(java.awt.event.WindowEvent event) {
                    game.left = game.right = game.jumpHeld = game.jumpRequested = false;
                }
            });
            frame.setVisible(true);
            game.timer.start();
            if (args.length == 1 && "--window-test".equals(args[0])) {
                Timer close = new Timer(450, event -> {
                    System.out.println("Amber Trail opened a desktop window.");
                    System.exit(0);
                });
                close.setRepeats(false);
                close.start();
            }
        });
    }
}
