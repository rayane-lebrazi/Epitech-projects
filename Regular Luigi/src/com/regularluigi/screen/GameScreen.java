package com.regularluigi.screen;

import com.regularluigi.combat.CombatResolver;
import com.regularluigi.input.GameInput;
import com.regularluigi.menus.GameMenu;
import com.regularluigi.pickups.Pickup;
import com.regularluigi.pickups.PickupType;
import com.regularluigi.rendering.WorldRenderer;

import com.regularluigi.entities.Enemy;
import com.regularluigi.entities.EnemyType;
import com.regularluigi.entities.Player;
import com.regularluigi.levels.Stage;
import com.regularluigi.progress.Score;
import java.awt.*;
import java.awt.image.BufferedImage;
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
    private final CombatResolver combat = new CombatResolver();
    private final WorldRenderer world = new WorldRenderer();
    private final GameInput input = new GameInput(this, this::handleMenuArrow);
    private Stage stage;
    private int stageIndex;
    private Player player;
    private Score score;
    private State state;
    private String deathReason;

    public GameScreen() {
        setPreferredSize(new Dimension(VIEW_WIDTH, VIEW_HEIGHT));
        setFocusable(true);
        input.bind("pressed R", this::retryShortcut);
        input.bind("pressed ENTER", this::confirmMenu);
        input.bind("released P", this::togglePause);
        input.bindPointer(point -> menuPointer(point.x, point.y), point -> {
            GameMenu.Choice choice = menuPointer(point.x, point.y);
            if (choice != null) runChoice(choice);
        });
        reset();
        changeState(State.MENU);
    }

    public void clearInput() { input.clear(); }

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
        player.move(input.direction(), input.consumeJump(), input.jumpHeld(), input.diveHeld(),
                stage.width(), stage.platforms());
        if (player.feet() > FLOOR && player.verticalSpeed() >= 0) {
            player.fall();
            die("You fell into a pit.");
            return;
        }

        for (Enemy enemy : stage.enemies()) {
            if (enemy.hits() == 0) continue;
            double previousTop = enemy.top();
            enemy.move(player.x(), player.y());
            CombatResolver.Outcome outcome = combat.resolve(player, enemy, previousFeet, previousTop);
            if (outcome == CombatResolver.Outcome.ENEMY_DEFEATED) score.recordDefeat();
            if (outcome == CombatResolver.Outcome.PLAYER_DEFEATED) {
                die("You ran out of hearts.");
                return;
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

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        double scale = viewportScale();
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, getWidth(), getHeight());
        g.translate((getWidth() - VIEW_WIDTH * scale) / 2, (getHeight() - VIEW_HEIGHT * scale) / 2);
        g.scale(scale, scale);
        g.clipRect(0, 0, VIEW_WIDTH, VIEW_HEIGHT);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        GameMenu.Page page = menuPage();
        if (page == GameMenu.Page.TITLE) world.drawTitleBackdrop(g);
        else world.drawStage(g, stage, stageIndex, player, score, state == State.PLAYING);
        if (page != null) menu.draw(g, page, menuDetail(page), menuStats(page));
        g.dispose();
    }

    private final GameMenu menu = new GameMenu();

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

    private boolean handleMenuArrow(int direction) {
        GameMenu.Page page = menuPage();
        if (page == null) return false;
        menu.move(page, direction);
        repaint();
        return true;
    }

    private double viewportScale() {
        return Math.min(getWidth() / (double) VIEW_WIDTH, getHeight() / (double) VIEW_HEIGHT);
    }

    private GameMenu.Choice menuPointer(int x, int y) {
        GameMenu.Page page = menuPage();
        if (page == null) return null;
        double scale = viewportScale();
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
        check(game.world.loadedIconCount() == PickupType.values().length, "packaged icons decode");
        BufferedImage enemyPreview = new BufferedImage(100, 100, BufferedImage.TYPE_INT_ARGB);
        Graphics2D enemyGraphics = enemyPreview.createGraphics();
        try {
            check(game.world.drawEnemySprite(enemyGraphics, game.stage.enemies().get(0), 10, 30),
                    "monster sheet decodes and renders");
            Enemy previewDemon = Enemy.create(0, 100, EnemyType.CHASER);
            previewDemon.move(0, FLOOR - PLAYER_H);
            check(!previewDemon.facesRight() && game.world.drawEnemySprite(enemyGraphics, previewDemon, 55, 30),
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
        game.getActionMap().get("pressed RIGHT").actionPerformed(null);
        game.getActionMap().get("pressed SPACE").actionPerformed(null);
        for (int i = 0; i < 38; i++) game.tick();
        check(game.score.gems() == 1 && game.player.x() > 200, "jump and collection");
        game.reset();
        game.player.place(524, game.player.y(), game.player.verticalSpeed());
        game.getActionMap().get("pressed RIGHT").actionPerformed(null);
        game.getActionMap().get("pressed SPACE").actionPerformed(null);
        for (int i = 0; i < 46; i++) game.tick();
        check(game.player.x() >= 650 && game.score.gems() == 1 && game.state == State.PLAYING, "pit jump");
        game.reset();
        game.player.place(553, game.player.y(), game.player.verticalSpeed());
        game.getActionMap().get("pressed RIGHT").actionPerformed(null);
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
        game.player.takeHit(enemy);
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
            check(game.world.cameraX(game.stage, game.player) > 0, "scrolling");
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
        game.getActionMap().get("pressed RIGHT").actionPerformed(null);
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
        getActionMap().get("pressed RIGHT").actionPerformed(null);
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
