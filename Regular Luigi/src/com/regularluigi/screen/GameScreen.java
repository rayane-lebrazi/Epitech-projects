package com.regularluigi.screen;

import com.regularluigi.entities.*;
import com.regularluigi.levels.Stage;
import com.regularluigi.levels.Platform;
import com.regularluigi.managers.Score;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import javax.swing.*;
import static com.regularluigi.GameRules.*;
import static com.regularluigi.levels.Stage.STAGE_COUNT;

/** Swing screen that coordinates input, level progress, simulation, and drawing. */
public final class GameScreen extends JPanel {
    private enum State { PLAYING, DEAD, BETWEEN_STAGES, WON, MENU, PAUSED }

    public void start() { timer.start(); }

    private final Timer timer = new Timer(1000 / 60, event -> {
        tick();
        repaint();
    });
    private final ResourcePack resourcePack = new ResourcePack();
    private final EnemySprites enemySprites = new EnemySprites();
    private final Set<String> jumpKeys = new HashSet<>();
    private final Set<String> downKeys = new HashSet<>();
    private Stage stage;
    private int stageIndex;
    private Player player;
    private Score score;
    private boolean left, right, jumpRequested;
    private State state;
    private String deathReason;

    public GameScreen() {
        setPreferredSize(new Dimension(VIEW_WIDTH, VIEW_HEIGHT));
        setFocusable(true);
        bindMove("LEFT", true);
        bindMove("A", true);
        bindMove("RIGHT", false);
        bindMove("D", false);
        bindJump("SPACE");
        bindJump("UP");
        bindDown("DOWN");
        bindDown("S");
        bind("pressed R", this::retryShortcut);
        bind("pressed ENTER", this::confirmMenu);
        prepareMenus();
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
            if (jumpKeys.isEmpty()) jumpRequested = true;
            jumpKeys.add(key);
        });
        bind("released " + key, () -> jumpKeys.remove(key));
    }

    private void bindDown(String key) {
        bind("pressed " + key, () -> downKeys.add(key));
        bind("released " + key, () -> downKeys.remove(key));
    }

    public void clearInput() {
        left = right = jumpRequested = false;
        jumpKeys.clear();
        downKeys.clear();
    }

    private void bind(String stroke, Runnable task) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(stroke), stroke);
        getActionMap().put(stroke, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) {
                if (!handleMenuArrow(stroke)) task.run();
            }
        });
    }

    private void reset() {
        stageIndex = 0;
        loadStage(MAX_HEARTS);
    }

    private void restartStage() {
        if (state == State.WON) reset();
        else loadStage(MAX_HEARTS);
    }

    private void advanceStage() {
        if (state != State.BETWEEN_STAGES) return;
        stageIndex++;
        loadStage(player.hearts());
    }

    private void loadStage(int startingHearts) {
        stage = Stage.create(stageIndex);
        player = new Player(startingHearts);
        score = new Score();
        deathReason = "";
        changeState(State.PLAYING);

    }

    /** Advances one fixed simulation tick and resolves contacts. */
    private void tick() {
        if (state != State.PLAYING) return;
        double previousFeet = player.feet();
        int direction = (right ? 1 : 0) - (left ? 1 : 0);
        player.move(direction, jumpRequested, !jumpKeys.isEmpty(), !downKeys.isEmpty(),
                stage.width(), stage.platforms());
        jumpRequested = false;
        if (player.feet() > FLOOR && player.verticalSpeed() >= 0) {
            player.fall();
            die("You fell into a pit.");
            return;
        }

        for (Enemy enemy : stage.enemies()) {
            if (enemy.hits() == 0) continue;
            double previousTop = enemy.top();
            enemy.move(player.x(), player.y());
            double enemyTop = enemy.top();
            if (!player.bounds().intersects(enemy.x(), enemyTop, ENEMY_W, ENEMY_H)) continue;
            if (previousFeet <= previousTop && player.verticalSpeed() >= 0) {
                enemy.stomp();
                if (enemy.hits() == 0) score.recordDefeat();
                player.bounce(enemyTop);
            } else if (player.invulnerableTicks() == 0) {
                takeHit(enemy);
                if (state == State.DEAD) return;
            }
        }

        for (Pickup pickup : stage.pickups()) {
            if (!pickup.isCollected() && player.bounds().intersects(pickup.x() - 12, pickup.y() - 13, 24, 26)) {
                collect(pickup);
            }
        }
        if (exitReady() && player.bounds().intersects(stage.exit())) {
            changeState(stageIndex == STAGE_COUNT - 1 ? State.WON : State.BETWEEN_STAGES);
        }
    }

    private void takeHit(Enemy enemy) {
        player.takeHit(enemy);
        if (player.hearts() == 0) die("You ran out of hearts.");
    }

    private void die(String reason) {
        deathReason = reason;
        changeState(State.DEAD);
    }

    private void collect(Pickup pickup) {
        if (!pickup.tryCollect()) return;
        if (pickup.type() == PickupType.GEM) score.addGem();
        else player.apply(pickup.type());
    }

    private boolean exitReady() {
        return score.exitReady(stage.gemGoal());
    }

    private int cameraX() {
        return (int) Math.max(0, Math.min(stage.width() - VIEW_WIDTH, player.x() - VIEW_WIDTH * 0.36));
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        double scale = Math.min(getWidth() / (double) VIEW_WIDTH, getHeight() / (double) VIEW_HEIGHT);
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, getWidth(), getHeight());
        g.translate((getWidth() - VIEW_WIDTH * scale) / 2, (getHeight() - VIEW_HEIGHT * scale) / 2);
        g.scale(scale, scale);
        g.clipRect(0, 0, VIEW_WIDTH, VIEW_HEIGHT);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        GameMenu.Page page = menuPage();
        if (page == GameMenu.Page.TITLE) {
            TrailArtwork.drawBackdrop(g, 0, 0);
        } else {
            int cameraX = cameraX();
            TrailArtwork.drawBackdrop(g, stageIndex, cameraX);
            g.translate(-cameraX, 0);
            drawLevel(g, cameraX);
            drawCharacters(g, cameraX);
            g.translate(cameraX, 0);
            drawHud(g);
        }
        if (page != null) menu.draw(g, page, menuDetail(page), menuStats(page));
        g.dispose();
    }

    private void drawLevel(Graphics2D g, int cameraX) {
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
        g.setColor(new Color(exitReady() ? 0xA0F2C2 : 0x8996AC));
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

    private void drawCharacters(Graphics2D g, int cameraX) {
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
            if (!enemySprites.draw(g, enemy, enemyLeft, top)) {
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
        if (player.invulnerableTicks() > 0 && player.invulnerableTicks() / 5 % 2 == 0 && state == State.PLAYING) return;
        int px = (int) player.x();
        int py = (int) player.y();
        if (player.hasShield()) {
            g.setColor(new Color(0x87C9FF));
            g.drawOval(px - 6, py - 4, PLAYER_W + 12, PLAYER_H + 8);
        }
        TrailArtwork.drawHero(g, px, py, PLAYER_W, player.facesRight());
    }

    private void drawHud(Graphics2D g) {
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

    private final GameMenu menu = new GameMenu();

    private void prepareMenus() {
        bind("released P", this::togglePause);
        java.awt.event.MouseAdapter mouse = new java.awt.event.MouseAdapter() {
            @Override public void mouseMoved(java.awt.event.MouseEvent e) {
                menuPointer(e.getX(), e.getY());
            }

            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    GameMenu.Choice choice = menuPointer(e.getX(), e.getY());
                    if (choice != null) runChoice(choice);
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        reset();
        changeState(State.MENU);
    }

    private void changeState(State next) {
        state = next;
        clearInput();
        menu.reset();
        repaint();
    }

    private GameMenu.Page menuPage() {
        switch (state) {
            case MENU: return GameMenu.Page.TITLE;
            case PAUSED: return GameMenu.Page.PAUSE;
            case DEAD: return GameMenu.Page.DEFEAT;
            case BETWEEN_STAGES: return GameMenu.Page.STAGE_CLEAR;
            case WON: return GameMenu.Page.VICTORY;
            default: return null;
        }
    }

    private String menuDetail(GameMenu.Page page) {
        switch (page) {
            case PAUSE: return stage.name();
            case DEFEAT: return deathReason;
            case STAGE_CLEAR: return stage.name() + " complete.";
            case VICTORY: return "All " + STAGE_COUNT + " stages complete.";
            default: return "";
        }
    }

    private String menuStats(GameMenu.Page page) {
        if (page == GameMenu.Page.TITLE) return "";
        if (page == GameMenu.Page.VICTORY) {
            return "Hearts remaining  " + player.hearts() + " / " + MAX_HEARTS;
        }
        return "Stage " + (stageIndex + 1) + " / " + STAGE_COUNT + "     Gems  " + score.gems()
                + " / " + stage.gemGoal() + "     Hearts  " + player.hearts() + " / " + MAX_HEARTS;
    }

    private void togglePause() {
        if (state == State.PLAYING) changeState(State.PAUSED);
        else if (state == State.PAUSED) changeState(State.PLAYING);
    }

    private void retryShortcut() {
        if (state != State.MENU) restartStage();
    }

    private void confirmMenu() {
        GameMenu.Page page = menuPage();
        if (page != null) runChoice(menu.selected(page));
    }

    private boolean handleMenuArrow(String stroke) {
        GameMenu.Page page = menuPage();
        if (page == null) return false;
        int direction;
        if ("pressed UP".equals(stroke)) direction = -1;
        else if ("pressed DOWN".equals(stroke)) direction = 1;
        else return false;
        menu.move(page, direction);
        repaint();
        return true;
    }

    private GameMenu.Choice menuPointer(int x, int y) {
        GameMenu.Page page = menuPage();
        if (page == null) return null;
        double scale = Math.min(getWidth() / (double) VIEW_WIDTH, getHeight() / (double) VIEW_HEIGHT);
        if (scale <= 0) return null;
        double logicalX = (x - (getWidth() - VIEW_WIDTH * scale) / 2) / scale;
        double logicalY = (y - (getHeight() - VIEW_HEIGHT * scale) / 2) / scale;
        GameMenu.Choice choice = menu.selectAt(page, logicalX, logicalY);
        if (choice != null) repaint();
        return choice;
    }

    private void runChoice(GameMenu.Choice choice) {
        switch (choice) {
            case PLAY:
            case REPLAY: reset(); break;
            case RETRY: restartStage(); break;
            case CONTINUE: advanceStage(); break;
            case RESUME: changeState(State.PLAYING); break;
            case MAIN_MENU: changeState(State.MENU); break;
        }
    }

    private static void check(boolean passed, String test) {
        if (!passed) throw new IllegalStateException(test);
    }

    /** Exercises the level rules without opening a window. */
    public static void verifyGame() {
        GameScreen game = new GameScreen();
        check(game.resourcePack.iconCount() == PickupType.values().length, "packaged icons decode");
        BufferedImage enemyPreview = new BufferedImage(100, 100, BufferedImage.TYPE_INT_ARGB);
        Graphics2D enemyGraphics = enemyPreview.createGraphics();
        try {
            check(game.enemySprites.draw(enemyGraphics, game.stage.enemies().get(0), 10, 30),
                    "monster sheet decodes and renders");
            Enemy previewDemon = Enemy.create(0, 100, EnemyType.CHASER);
            previewDemon.move(0, FLOOR - PLAYER_H);
            check(!previewDemon.facesRight() && game.enemySprites.draw(enemyGraphics, previewDemon, 55, 30),
                    "demon sheet decodes and mirrors toward the player");
            for (int left : new int[]{10, 55}) {
                boolean visible = false;
                for (int px = left; px < left + ENEMY_W; px++) {
                    for (int py = 30; py < 60; py++) {
                        visible |= (enemyPreview.getRGB(px, py) >>> 24) != 0;
                    }
                }
                check(visible, "sprite crop contains visible pixels");
            }
        } finally {
            enemyGraphics.dispose();
        }
        double tapHeight = game.jumpHeight(1);
        double mediumHeight = game.jumpHeight(8);
        double fullHeight = game.jumpHeight(35);
        check(tapHeight < mediumHeight && mediumHeight < fullHeight && fullHeight > 140, "variable jump height");
        game.reset();
        game.getActionMap().get("pressed SPACE").actionPerformed(null);
        game.tick();
        game.tick();
        game.getActionMap().get("pressed DOWN").actionPerformed(null);
        game.tick();
        check(game.player.verticalSpeed() > 8.5, "Down reverses an airborne jump");
        game.getActionMap().get("released DOWN").actionPerformed(null);
        game.tick();
        check(game.player.verticalSpeed() < 11, "releasing Down restores ordinary gravity");
        game.reset();
        game.right = true;
        game.getActionMap().get("pressed SPACE").actionPerformed(null);
        for (int i = 0; i < 38; i++) game.tick();
        check(game.score.gems() == 1 && game.player.x() > 200, "jump and collection");
        game.reset();
        game.player.place(524, game.player.y(), game.player.verticalSpeed());
        game.right = true;
        game.getActionMap().get("pressed SPACE").actionPerformed(null);
        for (int i = 0; i < 46; i++) game.tick();
        check(game.player.x() >= 650 && game.score.gems() == 1 && game.state == State.PLAYING, "pit jump");
        game.reset();
        game.player.place(553, game.player.y(), game.player.verticalSpeed());
        game.right = true;
        game.tick();
        check(game.state == State.DEAD && game.player.hearts() == 0, "instant pit death");
        game.reset();
        Enemy enemy = game.stage.enemies().get(0);
        game.player.place(enemy.x() - 11, game.player.y(), game.player.verticalSpeed());
        game.tick();
        double hitX = game.player.x();
        check(game.player.hearts() == 2 && game.player.isKnockedBack() && game.state == State.PLAYING, "heart loss");
        game.tick();
        check(game.player.x() < hitX && game.player.hearts() == 2 && game.player.invulnerableTicks() > 0, "knockback and immunity");
        game.collect(new Pickup(0, 0, PickupType.SHIELD));
        game.takeHit(enemy);
        check(!game.player.hasShield() && game.player.hearts() == 2, "shield absorbs a hit");
        game.collect(new Pickup(0, 0, PickupType.HEART));
        game.collect(new Pickup(0, 0, PickupType.HEART));
        check(game.player.hearts() == MAX_HEARTS, "healing caps at max");
        game.reset();
        game.collect(new Pickup(0, 0, PickupType.SPRING));
        game.getActionMap().get("pressed SPACE").actionPerformed(null);
        game.tick();
        check(game.player.springJumps() == 2 && game.player.verticalSpeed() < -15, "spring power-up");
        game.reset();
        enemy = game.stage.enemies().get(0);
        game.player.place(enemy.x(), 385, 8);
        game.tick();
        check(enemy.hits() == 0 && game.player.verticalSpeed() < 0 && game.state == State.PLAYING, "stomp");
        int enemies = 0;
        for (int index = 0; index < STAGE_COUNT; index++) {
            check(game.stageIndex == index && game.stage.width() > VIEW_WIDTH * 2, "stage order and length");
            enemies += game.stage.enemies().size();
            game.player.place(game.stage.exit().x, FLOOR - PLAYER_H, 0);
            game.tick();
            check(game.state == State.PLAYING, "exit stays locked before the objectives");
            for (Pickup pickup : game.stage.pickups()) {
                if (pickup.type() == PickupType.GEM) game.collect(pickup);
            }
            game.score.recordDefeat();
            game.tick();
            check(game.cameraX() > 0, "scrolling");
            if (index < STAGE_COUNT - 1) {
                check(game.state == State.BETWEEN_STAGES, "stage cleared");
                game.advanceStage();
            }
        }
        check(game.state == State.WON && enemies == 31, "final exit and enemy count");
        game.stageIndex = 1;
        game.loadStage(2);
        Enemy armored = game.stage.enemies().get(2);
        for (int remaining = 1; remaining >= 0; remaining--) {
            game.player.place(armored.x(), 385, 8);
            game.tick();
            check(armored.hits() == remaining && game.player.hearts() == 2, "armored enemy stomp");
        }
        game.stageIndex = 3;
        game.loadStage(MAX_HEARTS);
        Enemy flyer = game.stage.enemies().get(1);
        double originalTop = flyer.top();
        flyer.move(0, 0);
        check(flyer.top() != originalTop && flyer.top() < FLOOR - ENEMY_H, "flying patrol");
        game.player.place(flyer.x(), flyer.top() - PLAYER_H - 2, 9);
        game.tick();
        check(flyer.hits() == 0, "airborne stomp");
        Enemy chaser = game.stage.enemies().get(0);
        double originalX = chaser.x();
        chaser.move(originalX - 65, FLOOR - PLAYER_H);
        check(chaser.x() < originalX, "chaser reverses toward the player");
        game.restartStage();
        game.collect(new Pickup(0, 0, PickupType.SPEED));
        game.right = true;
        double beforeBoost = game.player.x();
        game.tick();
        check(game.player.x() - beforeBoost > 6 && game.player.speedTicks() == 329, "speed boost");
        game.collect(new Pickup(0, 0, PickupType.DOUBLE_JUMP));
        game.getActionMap().get("pressed SPACE").actionPerformed(null);
        game.tick();
        game.getActionMap().get("released SPACE").actionPerformed(null);
        game.tick();
        game.getActionMap().get("pressed SPACE").actionPerformed(null);
        game.tick();
        check(game.player.verticalSpeed() < -10 && game.player.airJumps() == 2, "powered air jump");
        game.getActionMap().get("released SPACE").actionPerformed(null);
        game.getActionMap().get("pressed SPACE").actionPerformed(null);
        game.tick();
        check(game.player.airJumps() == 2, "one air jump per takeoff");
        game.state = State.WON;
        game.restartStage();
        check(game.stageIndex == 0 && game.player.hearts() == MAX_HEARTS, "restart after win");
        game.loadStage(1);
        game.player.place(game.stage.enemies().get(0).x(), game.player.y(), game.player.verticalSpeed());
        game.tick();
        check(game.player.hearts() == 0 && game.state == State.DEAD, "final hit");
        GameScreen screen = new GameScreen();
        screen.verifyMenus();
        screen.reset();
        check(screen.getPreferredSize().equals(new Dimension(960, 540)), "preferred viewport size");
        BufferedImage normal = screen.renderTestFrame(960, 540);
        check(normal.getRGB(30, 30) == 0xFF132F2D, "HUD paints in the game area");
        check(normal.getRGB(77, 424) == 0xFF53B94F, "green cap paints at the spawn position");
        check(normal.getRGB(30, 480) == 0xFF5F4635, "ground paints below the player");
        check(normal.getRGB(940, 100) != Color.BLACK.getRGB(), "scenery reaches the right edge");

        BufferedImage wide = screen.renderTestFrame(1200, 540);
        check(wide.getRGB(102, 480) == Color.BLACK.getRGB()
                && wide.getRGB(1100, 480) == Color.BLACK.getRGB(), "scenery stays inside the letterbox");
        check(wide.getRGB(197, 424) == normal.getRGB(77, 424), "wider viewport centers the game");
        System.out.println("Regular Luigi gameplay tests passed.");
    }

    private void verifyMenus() {
        check(state == State.MENU, "starts on the title screen");
        Player startingPlayer = player;
        tick();
        check(player == startingPlayer && state == State.MENU, "title screen waits to start");
        int winWidth = VIEW_WIDTH + 240;
        BufferedImage title = renderTestFrame(winWidth, VIEW_HEIGHT);
        check(title.getRGB(220, 320) == 0xFFC9EE9C, "play button renders on the title screen");
        check(menuPointer(100, 320) == null, "letterbox rejects the unscaled button coordinates");
        dispatchEvent(new java.awt.event.MouseEvent(this, java.awt.event.MouseEvent.MOUSE_CLICKED,
                0, 0, 220, 320, 1, false, java.awt.event.MouseEvent.BUTTON1));
        check(state == State.PLAYING, "letterboxed mouse click starts the game");

        double startX = player.x();
        getActionMap().get("released P").actionPerformed(null);
        check(state == State.PAUSED, "P pauses");
        right = true;
        tick();
        check(player.x() == startX, "pause freezes player movement");
        getActionMap().get("pressed ENTER").actionPerformed(null);
        tick();
        check(state == State.PLAYING && player.x() == startX, "resume clears held movement");

        die("You fell into a pit.");
        getActionMap().get("pressed DOWN").actionPerformed(null);
        getActionMap().get("pressed ENTER").actionPerformed(null);
        check(state == State.MENU, "keyboard can return from defeat to the main menu");
        getActionMap().get("pressed ENTER").actionPerformed(null);
        check(state == State.PLAYING, "Enter starts a new game");

        changeState(State.BETWEEN_STAGES);
        getActionMap().get("pressed ENTER").actionPerformed(null);
        check(stageIndex == 1 && state == State.PLAYING, "next-stage menu continues");

        stageIndex = STAGE_COUNT - 1;
        changeState(State.WON);
        getActionMap().get("pressed ENTER").actionPerformed(null);
        check(stageIndex == 0 && state == State.PLAYING, "winning screen starts a fresh run");
    }

    private BufferedImage renderTestFrame(int width, int height) {
        setSize(width, height);
        BufferedImage frame = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = frame.createGraphics();
        try {
            paint(graphics);
        } finally {
            graphics.dispose();
        }
        return frame;
    }

    private double jumpHeight(int heldTicks) {
        reset();
        double start = player.y();
        double apex = player.y();
        getActionMap().get("pressed SPACE").actionPerformed(null);
        for (int tick = 0; tick < 60; tick++) {
            if (tick == heldTicks) getActionMap().get("released SPACE").actionPerformed(null);
            tick();
            apex = Math.min(apex, player.y());
        }
        return start - apex;
    }

}
