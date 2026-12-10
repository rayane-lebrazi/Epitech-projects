import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;

/** A scrolling platformer with Java-drawn scenery and pixel-art pickups. */
public final class RegularLuigi extends JPanel {
    private static final int WIDTH = 960;
    private static final int HEIGHT = 540;
    private static final int PLAYER_W = 30;
    private static final int PLAYER_H = 38;
    private static final int ENEMY_W = 36;
    private static final int ENEMY_H = 30;
    private static final int FLOOR = 455;
    private static final int MAX_HEARTS = 3;
    private static final double GRAVITY = 0.58;
    private static final double RELEASE_SPEED = -5.2;
    private static final double DIVE_START_SPEED = 8.5;
    private static final double DIVE_GRAVITY = 1.35;
    private static final double TERMINAL_SPEED = 17;
    private static final double DIVE_TERMINAL_SPEED = 24;

    private enum State { PLAYING, DEAD, BETWEEN_STAGES, WON }

    private enum PickupType {
        GEM(0xFFCA71, "", "gem"),
        HEART(0xF889A1, "+", "heart"),
        SHIELD(0x87C9FF, "S", "shield"),
        SPRING(0xCBA4FF, "^", "spring"),
        SPEED(0xFFD56E, ">", "speed"),
        DOUBLE_JUMP(0x95F1DE, "2", "double-jump");

        final Color color;
        final String mark;

        final String icon;

        PickupType(int color, String mark, String icon) {
            this.color = new Color(color);
            this.mark = mark;
            this.icon = icon;
        }
    }

    /** Decodes each packaged PNG once and draws it without blurring pixel edges. */
    private static final class ResourcePack {
        private final EnumMap<PickupType, BufferedImage> icons = new EnumMap<>(PickupType.class);

        ResourcePack() {
            for (PickupType type : PickupType.values()) {
                try (InputStream input = RegularLuigi.class.getResourceAsStream(
                        "/assets/raven/" + type.icon + ".png")) {
                    if (input == null) continue;
                    BufferedImage icon = ImageIO.read(input);
                    if (icon != null) icons.put(type, icon);
                } catch (IOException failure) {
                    System.err.println("Could not load " + type.icon + " artwork: " + failure.getMessage());
                }
            }
        }

        boolean drawIcon(Graphics2D graphics, PickupType type, int x, int y, int size) {
            BufferedImage image = icons.get(type);
            if (image == null) return false;
            Graphics2D pixels = (Graphics2D) graphics.create();
            pixels.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            pixels.drawImage(image, x, y, size, size, null);
            pixels.dispose();
            return true;
        }
    }

    /** Draws the eight walk frames from each of the two 100-pixel-cell sprite sheets. */
    private static final class EnemySprites {
        private static final int CELL = 100;
        private static final int FRAMES = 8;
        private final BufferedImage demon = load("demon-walk");
        private final BufferedImage monster = load("monster-walk");

        private static BufferedImage load(String name) {
            try (InputStream input = RegularLuigi.class.getResourceAsStream(
                    "/assets/tiny-rpg/" + name + ".png")) {
                if (input == null) return null;
                BufferedImage sheet = ImageIO.read(input);
                if (sheet != null && sheet.getWidth() == CELL * FRAMES
                        && sheet.getHeight() == CELL) return sheet;
            } catch (IOException failure) {
                System.err.println("Could not load enemy artwork: " + failure.getMessage());
            }
            return null;
        }

        boolean draw(Graphics2D graphics, Enemy enemy, int left, int top) {
            boolean useDemon = enemy.type == EnemyType.FLYER
                    || enemy.type == EnemyType.CHASER || enemy.type == EnemyType.ARMORED;
            BufferedImage sheet = useDemon ? demon : monster;
            if (sheet == null) return false;
            int frameDuration = enemy.type == EnemyType.DASHER || enemy.type == EnemyType.CHASER ? 5 : 8;
            int frame = enemy.animationTick / frameDuration % FRAMES * CELL;
            // A tight crop removes the sheet padding while keeping the feet aligned.
            int cropLeft = useDemon ? 40 : 39;
            int cropTop = useDemon ? 36 : 39;
            int drawWidth = ENEMY_W + 4;
            int drawHeight = useDemon ? 38 : 33;
            int x = left - 2;
            int bottom = top + ENEMY_H;
            Graphics2D pixels = (Graphics2D) graphics.create();
            pixels.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            int start = enemy.facingRight ? x : x + drawWidth;
            int end = enemy.facingRight ? x + drawWidth : x;
            pixels.drawImage(sheet, start, bottom - drawHeight, end, bottom,
                    frame + cropLeft, cropTop, frame + cropLeft + 25, 60, null);
            pixels.dispose();
            return true;
        }
    }

    private enum EnemyType {
        PATROL(1.65, 1, 0xDA7180),
        DASHER(3.10, 1, 0xE7A064),
        ARMORED(1.15, 2, 0xB497E1),
        FLYER(2.05, 1, 0x70CFE9),
        CHASER(3.55, 1, 0xF28B76);

        final double speed;
        final int hits;
        final Color color;

        EnemyType(double speed, int hits, int color) {
            this.speed = speed;
            this.hits = hits;
            this.color = new Color(color);
        }
    }

    /** One collectible or power-up, with stage-local collection state. */
    private static final class Pickup {
        final int x, y;
        final PickupType type;
        boolean collected;

        Pickup(int x, int y, PickupType type) {
            this.x = x;
            this.y = y;
            this.type = type;
        }
    }

    /** An enemy that patrols, flies, or pursues within its territory. */
    private static final class Enemy {
        final int left, right;
        final EnemyType type;
        double x, speed;
        private int flightTick, animationTick;
        private boolean facingRight = true;
        int hits;

        Enemy(int left, int right, EnemyType type) {
            this.left = left;
            this.right = right;
            this.type = type;
            x = (left + right) / 2.0;
            speed = type.speed;
            hits = type.hits;
        }

        double top() {
            if (type != EnemyType.FLYER) return FLOOR - ENEMY_H;
            return FLOOR - ENEMY_H - 85 + 19 * Math.sin(flightTick * 0.065);
        }

        void move(double playerX, double playerY) {
            animationTick = (animationTick + 1) % 320;
            if (type == EnemyType.FLYER) flightTick++;
            if (type == EnemyType.CHASER) {
                double distance = playerX + PLAYER_W / 2.0 - (x + ENEMY_W / 2.0);
                if (Math.abs(distance) < 250 && playerY + PLAYER_H > FLOOR - 108) {
                    if (distance != 0) facingRight = distance > 0;
                    x = Math.max(left, Math.min(right, x + Math.copySign(
                            Math.min(type.speed, Math.abs(distance)), distance)));
                    return;
                }
            }
            facingRight = speed > 0;
            x += speed;
            if (x <= left || x >= right) {
                x = Math.max(left, Math.min(right, x));
                speed = -speed;
            }
        }
    }

    /** Creates a fresh copy of every platform, pickup, and enemy in a stage. */
    private static final class Stage {
        final String name;
        int gemGoal;
        final int width;
        final Rectangle exit;
        final java.util.List<Rectangle> platforms = new java.util.ArrayList<>();
        final java.util.List<Pickup> pickups = new java.util.ArrayList<>();
        final java.util.List<Enemy> enemies = new java.util.ArrayList<>();

        Stage(String name, int width, int[][] ground, int[][] ledges) {
            this.name = name;
            this.width = width;
            exit = new Rectangle(width - 102, 385, 54, 70);
            for (int[] span : ground) {
                platforms.add(new Rectangle(span[0], FLOOR, span[1] - span[0], HEIGHT - FLOOR));
            }
            for (int[] ledge : ledges) {
                platforms.add(new Rectangle(ledge[0], ledge[1], ledge[2], 16));
            }
        }

        Stage add(PickupType type, int... coordinates) {
            for (int i = 0; i < coordinates.length; i += 2) {
                pickups.add(new Pickup(coordinates[i], coordinates[i + 1], type));
                if (type == PickupType.GEM) gemGoal++;
            }
            return this;
        }

        Stage enemy(int left, int right, EnemyType type) {
            enemies.add(new Enemy(left, right, type));
            return this;
        }
    }

    private static final int STAGE_COUNT = 5;

    private static Stage createStage(int index) {
        switch (index) {
            case 0:
                return new Stage("Sunset Cliffs", 2330,
                        new int[][]{{0, 555}, {650, 1230}, {1337, 1830}, {1935, 2330}},
                        new int[][]{{170, 375, 128}, {341, 328, 120}, {715, 363, 135},
                                    {945, 345, 140}, {1430, 365, 125}, {2015, 373, 140}})
                        .add(PickupType.GEM, 226, 347, 399, 300, 597, 334, 775, 335,
                                1003, 317, 1279, 334, 1480, 337, 2071, 345)
                        .add(PickupType.SHIELD, 306, 427)
                        .add(PickupType.HEART, 1117, 426, 1968, 426)
                        .add(PickupType.SPRING, 1410, 426)
                        .enemy(425, 505, EnemyType.PATROL)
                        .enemy(857, 996, EnemyType.PATROL)
                        .enemy(1590, 1780, EnemyType.DASHER)
                        .enemy(2075, 2180, EnemyType.PATROL);
            case 1:
                return new Stage("Moonlit Quarry", 2840,
                        new int[][]{{0, 480}, {592, 1070}, {1186, 1660},
                                    {1778, 2220}, {2330, 2840}},
                        new int[][]{{215, 372, 112}, {642, 361, 130}, {805, 309, 119},
                                    {1240, 369, 130}, {1450, 346, 115}, {1860, 370, 132},
                                    {2398, 365, 126}, {2540, 313, 121}})
                        .add(PickupType.GEM, 265, 344, 530, 334, 691, 333, 855, 281,
                                1118, 334, 1505, 318, 1722, 334, 1920, 342, 2600, 285)
                        .add(PickupType.SHIELD, 351, 426, 1813, 426)
                        .add(PickupType.HEART, 1212, 426, 2363, 426)
                        .add(PickupType.SPRING, 979, 426)
                        .enemy(344, 430, EnemyType.DASHER)
                        .enemy(836, 1010, EnemyType.PATROL)
                        .enemy(1320, 1580, EnemyType.ARMORED)
                        .enemy(1950, 2165, EnemyType.DASHER)
                        .enemy(2545, 2700, EnemyType.PATROL);
            case 2:
                return new Stage("Violet Ridge", 3260,
                        new int[][]{{0, 545}, {660, 1120}, {1242, 1710}, {1830, 2290},
                                    {2410, 2795}, {2913, 3260}},
                        new int[][]{{169, 365, 126}, {322, 311, 128}, {740, 370, 130},
                                    {930, 318, 124}, {1315, 359, 127}, {1505, 308, 112},
                                    {1900, 363, 128}, {2090, 313, 123},
                                    {2480, 365, 110}, {2960, 359, 118}})
                        .add(PickupType.GEM, 227, 337, 378, 283, 600, 334, 794, 342,
                                985, 290, 1172, 334, 1560, 280, 1764, 334, 2150, 285,
                                2350, 334, 2535, 337, 2850, 334, 3015, 331)
                        .add(PickupType.SHIELD, 464, 426, 1857, 426, 2937, 426)
                        .add(PickupType.HEART, 698, 426, 1275, 426, 2448, 426)
                        .add(PickupType.SPRING, 1062, 426, 2217, 426)
                        .enemy(388, 485, EnemyType.ARMORED)
                        .enemy(828, 1040, EnemyType.DASHER)
                        .enemy(1410, 1630, EnemyType.ARMORED)
                        .enemy(1965, 2220, EnemyType.PATROL)
                        .enemy(2540, 2735, EnemyType.DASHER)
                        .enemy(3010, 3120, EnemyType.ARMORED);
            case 3:
                return new Stage("Tempest Canopy", 3620,
                        new int[][]{{0, 580}, {692, 1260}, {1375, 1990},
                                    {2104, 2700}, {2816, 3260}, {3371, 3620}},
                        new int[][]{{183, 370, 130}, {358, 320, 130}, {770, 365, 130},
                                    {970, 316, 130}, {1440, 369, 140}, {1640, 320, 132},
                                    {2180, 364, 132}, {2420, 330, 132}, {2900, 367, 136},
                                    {3450, 364, 110}})
                        .add(PickupType.GEM, 241, 342, 419, 292, 633, 334, 826, 337,
                                1028, 288, 1315, 334, 1502, 341, 1698, 292,
                                2046, 334, 2235, 336, 2478, 302, 2755, 334,
                                2965, 339, 3312, 334, 3495, 336)
                        .add(PickupType.SPEED, 319, 426, 1837, 426)
                        .add(PickupType.DOUBLE_JUMP, 733, 426, 2150, 426)
                        .add(PickupType.HEART, 1405, 426, 2846, 426)
                        .add(PickupType.SHIELD, 1110, 426, 3070, 426)
                        .enemy(437, 525, EnemyType.CHASER)
                        .enemy(786, 938, EnemyType.FLYER)
                        .enemy(1040, 1200, EnemyType.CHASER)
                        .enemy(1530, 1720, EnemyType.FLYER)
                        .enemy(2220, 2410, EnemyType.CHASER)
                        .enemy(2445, 2600, EnemyType.FLYER)
                        .enemy(2970, 3140, EnemyType.ARMORED);
            case 4:
                return new Stage("Stormkeep", 4110,
                        new int[][]{{0, 560}, {678, 1280}, {1400, 1950},
                                    {2068, 2670}, {2789, 3320}, {3438, 3800}, {3914, 4110}},
                        new int[][]{{180, 368, 126}, {349, 319, 136}, {752, 363, 135},
                                    {943, 314, 130}, {1480, 368, 135}, {1680, 324, 125},
                                    {2160, 367, 130}, {2360, 315, 135}, {2890, 368, 138},
                                    {3100, 325, 128}, {3515, 368, 138}, {3940, 360, 106}})
                        .add(PickupType.GEM, 237, 340, 410, 291, 620, 334, 805, 335,
                                1000, 286, 1336, 334, 1540, 340, 1738, 296,
                                2006, 334, 2218, 339, 2423, 287, 2729, 334,
                                2950, 340, 3155, 297, 3377, 334, 3575, 340, 3856, 334, 3990, 332)
                        .add(PickupType.SPEED, 310, 426, 2515, 426)
                        .add(PickupType.DOUBLE_JUMP, 710, 426, 2825, 426)
                        .add(PickupType.HEART, 1425, 426, 2103, 426, 3470, 426)
                        .add(PickupType.SHIELD, 1094, 426, 3060, 426, 3940, 426)
                        .enemy(402, 508, EnemyType.CHASER)
                        .enemy(800, 975, EnemyType.FLYER)
                        .enemy(1000, 1220, EnemyType.ARMORED)
                        .enemy(1530, 1760, EnemyType.CHASER)
                        .enemy(2235, 2440, EnemyType.FLYER)
                        .enemy(2480, 2620, EnemyType.CHASER)
                        .enemy(2940, 3160, EnemyType.FLYER)
                        .enemy(3545, 3725, EnemyType.CHASER)
                        .enemy(3960, 4050, EnemyType.ARMORED);
            default:
                throw new IllegalArgumentException("Unknown stage: " + index);
        }
    }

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
    private double x, y, vy, knockback;
    private boolean left, right, jumpRequested, jumpRising, onGround, facingRight;
    private boolean shield, defeatedEnemy, airJumpReady;
    private int speedTicks, airJumps;
    private int hearts, gemCount, springJumps, invulnerableTicks, knockbackTicks;
    private State state;
    private String deathReason;

    private RegularLuigi() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setFocusable(true);
        bindMove("LEFT", true);
        bindMove("A", true);
        bindMove("RIGHT", false);
        bindMove("D", false);
        bindJump("SPACE");
        bindJump("UP");
        bindDown("DOWN");
        bindDown("S");
        bind("pressed R", this::restartStage);
        bind("pressed ENTER", this::advanceStage);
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
            if (jumpKeys.isEmpty()) jumpRequested = true;
            jumpKeys.add(key);
        });
        bind("released " + key, () -> jumpKeys.remove(key));
    }

    private void bindDown(String key) {
        bind("pressed " + key, () -> downKeys.add(key));
        bind("released " + key, () -> downKeys.remove(key));
    }

    private void clearInput() {
        left = right = jumpRequested = false;
        jumpKeys.clear();
        downKeys.clear();
    }

    private void bind(String stroke, Runnable task) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(stroke), stroke);
        getActionMap().put(stroke, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) {
                task.run();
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
        loadStage(hearts);
    }

    private void loadStage(int startingHearts) {
        stage = createStage(stageIndex);
        hearts = startingHearts;
        x = 57;
        y = FLOOR - PLAYER_H;
        vy = knockback = 0;
        onGround = facingRight = true;
        clearInput();
        jumpRising = false;
        shield = defeatedEnemy = airJumpReady = false;
        speedTicks = airJumps = 0;
        gemCount = springJumps = invulnerableTicks = knockbackTicks = 0;
        state = State.PLAYING;
        deathReason = "";
    }

    /** Advances one fixed simulation tick and resolves contacts. */
    private void tick() {
        if (state != State.PLAYING) return;
        if (invulnerableTicks > 0) invulnerableTicks--;
        if (jumpRequested && knockbackTicks == 0) {
            if (onGround) {
                vy = springJumps > 0 ? -16.3 : -13.4;
                if (springJumps > 0) springJumps--;
                airJumpReady = true;
                jumpRising = true;
            } else if (airJumpReady && airJumps > 0 && downKeys.isEmpty()) {
                vy = -11.8;
                airJumpReady = false;
                airJumps--;
                jumpRising = true;
            }
        }
        jumpRequested = false;
        double previousFeet = y + PLAYER_H;
        int direction = (right ? 1 : 0) - (left ? 1 : 0);
        if (direction != 0) facingRight = direction > 0;
        double horizontal = direction * (speedTicks > 0 ? 6.3 : 4.5);
        if (speedTicks > 0) speedTicks--;
        if (knockbackTicks > 0) {
            horizontal = knockback;
            knockback *= 0.88;
            knockbackTicks--;
        }
        x = Math.max(0, Math.min(stage.width - PLAYER_W, x + horizontal));

        updateVerticalSpeed();
        y += vy;
        onGround = false;
        if (vy >= 0) {
            double landing = Double.POSITIVE_INFINITY;
            for (Rectangle platform : stage.platforms) {
                if (x < platform.getMaxX() && x + PLAYER_W > platform.x
                        && previousFeet <= platform.y && y + PLAYER_H >= platform.y) {
                    landing = Math.min(landing, platform.y);
                }
            }
            if (landing < Double.POSITIVE_INFINITY) {
                y = landing - PLAYER_H;
                vy = 0;
                onGround = true;
                jumpRising = false;
            } else if (y + PLAYER_H > FLOOR) {
                die("You fell into a pit.", true);
                return;
            }
        }

        for (Enemy enemy : stage.enemies) {
            if (enemy.hits == 0) continue;
            double previousTop = enemy.top();
            enemy.move(x, y);
            double enemyTop = enemy.top();
            if (!playerBounds().intersects(enemy.x, enemyTop, ENEMY_W, ENEMY_H)) continue;
            if (previousFeet <= previousTop && vy >= 0) {
                enemy.hits--;
                if (enemy.hits == 0) defeatedEnemy = true;
                y = enemyTop - PLAYER_H;
                vy = -8.2;
                jumpRising = false;
                onGround = false;
            } else if (invulnerableTicks == 0) {
                takeHit(enemy);
                if (state == State.DEAD) return;
            }
        }

        for (Pickup pickup : stage.pickups) {
            if (!pickup.collected && playerBounds().intersects(pickup.x - 12, pickup.y - 13, 24, 26)) {
                collect(pickup);
            }
        }
        if (exitReady() && playerBounds().intersects(stage.exit)) {
            state = stageIndex == STAGE_COUNT - 1 ? State.WON : State.BETWEEN_STAGES;
        }
    }

    private void updateVerticalSpeed() {
        boolean diving = !onGround && !downKeys.isEmpty();
        if (diving) {
            vy = Math.max(DIVE_START_SPEED, vy);
            jumpRising = false;
        } else if (jumpRising && jumpKeys.isEmpty()) {
            vy = Math.max(RELEASE_SPEED, vy);
            jumpRising = false;
        }
        vy = Math.min(diving ? DIVE_TERMINAL_SPEED : TERMINAL_SPEED,
                vy + (diving ? DIVE_GRAVITY : GRAVITY));
        if (vy >= 0) jumpRising = false;
    }

    private void takeHit(Enemy enemy) {
        if (shield) shield = false;
        else hearts--;
        if (hearts == 0) {
            die("You ran out of hearts.", false);
            return;
        }
        invulnerableTicks = 74;
        knockbackTicks = 16;
        knockback = x + PLAYER_W / 2.0 < enemy.x + ENEMY_W / 2.0 ? -8.5 : 8.5;
        vy = -6.8;
        jumpRising = false;
        onGround = false;
    }

    private void die(String reason, boolean pit) {
        if (pit) hearts = 0;
        state = State.DEAD;
        deathReason = reason;
        onGround = false;
    }

    private void collect(Pickup pickup) {
        pickup.collected = true;
        switch (pickup.type) {
            case GEM: gemCount++; break;
            case HEART: hearts = Math.min(MAX_HEARTS, hearts + 1); break;
            case SHIELD: shield = true; break;
            case SPRING: springJumps = 3; break;
            case SPEED: speedTicks = 330; break;
            case DOUBLE_JUMP: airJumps = 3; break;
        }
    }

    private boolean exitReady() {
        return gemCount == stage.gemGoal && defeatedEnemy;
    }

    private int cameraX() {
        return (int) Math.max(0, Math.min(stage.width - WIDTH, x - WIDTH * 0.36));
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
        int cameraX = cameraX();
        g.translate(-cameraX, 0);
        drawLevel(g, cameraX);
        drawCharacters(g, cameraX);
        g.translate(cameraX, 0);
        drawHud(g);
        if (state != State.PLAYING) drawEnd(g);
        g.dispose();
    }

    private void drawLandscape(Graphics2D g) {
        int[] skyColors = {0x886076, 0x496E86, 0x775B9A, 0x467666, 0x8D544C};
        Color lowSky = new Color(skyColors[stageIndex]);
        g.setPaint(new GradientPaint(0, 0, new Color(0x172946), 0, HEIGHT, lowSky));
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

    private void drawLevel(Graphics2D g, int cameraX) {
        for (Rectangle p : stage.platforms) {
            if (p.getMaxX() < cameraX || p.x > cameraX + WIDTH) continue;
            g.setColor(new Color(0x252F45));
            g.fillRoundRect(p.x, p.y, p.width, p.height, 10, 10);
            g.setColor(new Color(0x68AD99));
            g.fillRoundRect(p.x, p.y, p.width, 6, 6, 6);
            g.setColor(new Color(0x3A485F));
            for (int i = p.x + 12; i + 11 < p.getMaxX(); i += 31) {
                g.fillRect(i, p.y + 10, 11, 2);
            }
        }
        Rectangle exit = stage.exit;
        g.setColor(new Color(0x273349));
        g.fillRoundRect(exit.x, exit.y, exit.width, exit.height, 25, 25);
        g.setColor(new Color(exitReady() ? 0xA0F2C2 : 0x8996AC));
        g.setStroke(new BasicStroke(3));
        g.drawRoundRect(exit.x + 3, exit.y + 3, exit.width - 6, exit.height - 6, 20, 20);
        g.fillOval(exit.x + 34, exit.y + 37, 6, 6);
        for (Pickup pickup : stage.pickups) {
            if (!pickup.collected && pickup.x >= cameraX - 15 && pickup.x <= cameraX + WIDTH + 15) {
                drawPickup(g, pickup);
            }
        }
    }

    private void drawPickup(Graphics2D g, Pickup pickup) {
        int px = pickup.x;
        int py = pickup.y;
        if (resourcePack.drawIcon(g, pickup.type, px - 16, py - 16, 32)) return;
        g.setColor(pickup.type.color);
        if (pickup.type == PickupType.GEM) {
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
        g.drawString(pickup.type.mark, px - 6, py + 6);
    }

    private void drawCharacters(Graphics2D g, int cameraX) {
        for (Enemy enemy : stage.enemies) {
            if (enemy.hits == 0 || enemy.x + ENEMY_W < cameraX || enemy.x > cameraX + WIDTH) continue;
            int enemyLeft = (int) enemy.x;
            int top = (int) enemy.top();
            if (enemy.type == EnemyType.FLYER) {
                g.setColor(new Color(0xAFE6F1));
                int flap = (int) (5 * Math.sin(enemy.flightTick * 0.32));
                g.fillOval(enemyLeft - 8, top + 10 + flap, 17, 10);
                g.fillOval(enemyLeft + 28, top + 10 + flap, 17, 10);
            }
            if (!enemySprites.draw(g, enemy, enemyLeft, top)) {
                g.setColor(enemy.type.color);
                g.fillRoundRect(enemyLeft, top, ENEMY_W, ENEMY_H, 13, 13);
                g.setColor(new Color(0x422B45));
                int eye = enemy.type == EnemyType.CHASER ? 14 : 8;
                g.fillOval(enemyLeft + eye, top + 10, 6, 7);
                g.fillOval(enemyLeft + eye + 13, top + 10, 6, 7);
                g.fillRoundRect(enemyLeft + 6, top + 25, 24, 5, 4, 4);
            }
            if (enemy.type == EnemyType.DASHER || enemy.type == EnemyType.CHASER) {
                g.setColor(enemy.type.color);
                int trailingEdge = enemy.facingRight ? enemyLeft - 5 : enemyLeft + ENEMY_W;
                g.fillRect(trailingEdge, top + 19, 5, 2);
            }
            if (enemy.hits > 1) {
                g.setColor(new Color(0xEFE0FF));
                g.fillRoundRect(enemyLeft + 5, top + 1, 26, 6, 5, 5);
            }
        }
        if (invulnerableTicks > 0 && invulnerableTicks / 5 % 2 == 0 && state == State.PLAYING) return;
        int px = (int) x;
        int py = (int) y;
        if (shield) {
            g.setColor(new Color(0x87C9FF));
            g.drawOval(px - 6, py - 4, PLAYER_W + 12, PLAYER_H + 8);
        }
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
        g.fillRoundRect(20, 17, WIDTH - 40, 65, 19, 19);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        g.setColor(new Color(0xFFF1D7));
        g.drawString("Regular Luigi", 39, 45);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        g.setColor(new Color(0xB7CBDD));
        g.drawString("Stage " + (stageIndex + 1) + " / " + STAGE_COUNT + "    " + stage.name, 40, 67);
        for (int i = 0; i < MAX_HEARTS; i++) {
            drawHeart(g, 287 + 30 * i, 37, i < hearts);
        }
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        g.setColor(new Color(0xFFCC7C));
        g.drawString("Gems " + gemCount + "/" + stage.gemGoal, 390, 49);
        g.setColor(new Color(0xDDE7F1));
        g.drawString("Shield " + (shield ? "ON" : "-") + "     Spring " + springJumps, 494, 49);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        g.drawString("Dash " + ((speedTicks + 61) / 62) + "s   Air " + airJumps, 659, 49);
        if (!defeatedEnemy) g.drawString("Stomp one", 795, 49);
        g.drawString("R to retry", 857, 49);
        g.setColor(new Color(0x435271));
        g.fillRoundRect(287, 63, 635, 5, 5, 5);
        g.setColor(new Color(0x79DDC6));
        g.fillRoundRect(287, 63, (int) (635 * x / (stage.width - PLAYER_W)), 5, 5, 5);
        if (x < 120) {
            g.setColor(new Color(0xDDE7F1));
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

    private void drawEnd(Graphics2D g) {
        g.setColor(new Color(13, 19, 34, 185));
        g.fillRect(0, 0, WIDTH, HEIGHT);
        g.setColor(new Color(0x202F48));
        g.fillRoundRect(278, 185, 404, 169, 25, 25);
        g.setColor(new Color(0xFFF1D7));
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 32));
        String title = state == State.DEAD ? "Game over"
                : state == State.WON ? "Trail cleared!" : "Stage cleared!";
        center(g, title, 240);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 17));
        center(g, state == State.DEAD ? deathReason : "Gems collected this stage  " + gemCount, 274);
        center(g, state == State.BETWEEN_STAGES ? "Press Enter for the next stage"
                : state == State.WON ? "Press R to start a new run" : "Press R to retry this stage", 316);
    }

    private static void center(Graphics2D g, String text, int baseline) {
        g.drawString(text, (WIDTH - g.getFontMetrics().stringWidth(text)) / 2, baseline);
    }

    private static void check(boolean passed, String test) {
        if (!passed) throw new IllegalStateException(test);
    }

    /** Exercises the level rules without opening a window. */
    private static void verifyGame() {
        RegularLuigi game = new RegularLuigi();
        check(game.resourcePack.icons.size() == PickupType.values().length, "packaged icons decode");
        BufferedImage enemyPreview = new BufferedImage(100, 100, BufferedImage.TYPE_INT_ARGB);
        Graphics2D enemyGraphics = enemyPreview.createGraphics();
        try {
            check(game.enemySprites.draw(enemyGraphics, game.stage.enemies.get(0), 10, 30),
                    "monster sheet decodes and renders");
            Enemy previewDemon = new Enemy(0, 100, EnemyType.CHASER);
            previewDemon.move(0, FLOOR - PLAYER_H);
            check(!previewDemon.facingRight && game.enemySprites.draw(enemyGraphics, previewDemon, 55, 30),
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
        check(game.vy > DIVE_START_SPEED, "Down reverses an airborne jump");
        game.getActionMap().get("released DOWN").actionPerformed(null);
        game.tick();
        check(game.vy < 11, "releasing Down restores ordinary gravity");
        game.reset();
        game.right = true;
        game.getActionMap().get("pressed SPACE").actionPerformed(null);
        for (int i = 0; i < 38; i++) game.tick();
        check(game.gemCount == 1 && game.x > 200, "jump and collection");
        game.reset();
        game.x = 524;
        game.right = true;
        game.getActionMap().get("pressed SPACE").actionPerformed(null);
        for (int i = 0; i < 46; i++) game.tick();
        check(game.x >= 650 && game.gemCount == 1 && game.state == State.PLAYING, "pit jump");
        game.reset();
        game.x = 553;
        game.right = true;
        game.tick();
        check(game.state == State.DEAD && game.hearts == 0, "instant pit death");
        game.reset();
        Enemy enemy = game.stage.enemies.get(0);
        game.x = enemy.x - 11;
        game.tick();
        double hitX = game.x;
        check(game.hearts == 2 && game.knockbackTicks > 0 && game.state == State.PLAYING, "heart loss");
        game.tick();
        check(game.x < hitX && game.hearts == 2 && game.invulnerableTicks > 0, "knockback and immunity");
        game.collect(new Pickup(0, 0, PickupType.SHIELD));
        game.takeHit(enemy);
        check(!game.shield && game.hearts == 2, "shield absorbs a hit");
        game.collect(new Pickup(0, 0, PickupType.HEART));
        game.collect(new Pickup(0, 0, PickupType.HEART));
        check(game.hearts == MAX_HEARTS, "healing caps at max");
        game.reset();
        game.collect(new Pickup(0, 0, PickupType.SPRING));
        game.getActionMap().get("pressed SPACE").actionPerformed(null);
        game.tick();
        check(game.springJumps == 2 && game.vy < -15, "spring power-up");
        game.reset();
        enemy = game.stage.enemies.get(0);
        game.x = enemy.x;
        game.y = 385;
        game.vy = 8;
        game.tick();
        check(enemy.hits == 0 && game.vy < 0 && game.state == State.PLAYING, "stomp");
        int enemies = 0;
        for (int index = 0; index < STAGE_COUNT; index++) {
            check(game.stageIndex == index && game.stage.width > WIDTH * 2, "stage order and length");
            enemies += game.stage.enemies.size();
            game.x = game.stage.exit.x;
            game.y = FLOOR - PLAYER_H;
            game.vy = 0;
            game.tick();
            check(game.state == State.PLAYING, "exit stays locked before the objectives");
            for (Pickup pickup : game.stage.pickups) {
                if (pickup.type == PickupType.GEM) game.collect(pickup);
            }
            game.defeatedEnemy = true;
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
        Enemy armored = game.stage.enemies.get(2);
        for (int remaining = 1; remaining >= 0; remaining--) {
            game.x = armored.x;
            game.y = 385;
            game.vy = 8;
            game.tick();
            check(armored.hits == remaining && game.hearts == 2, "armored enemy stomp");
        }
        game.stageIndex = 3;
        game.loadStage(MAX_HEARTS);
        Enemy flyer = game.stage.enemies.get(1);
        double originalTop = flyer.top();
        flyer.move(0, 0);
        check(flyer.top() != originalTop && flyer.top() < FLOOR - ENEMY_H, "flying patrol");
        game.x = flyer.x;
        game.y = flyer.top() - PLAYER_H - 2;
        game.vy = 9;
        game.tick();
        check(flyer.hits == 0, "airborne stomp");
        Enemy chaser = game.stage.enemies.get(0);
        double originalX = chaser.x;
        chaser.move(originalX - 65, FLOOR - PLAYER_H);
        check(chaser.x < originalX, "chaser reverses toward the player");
        game.restartStage();
        game.collect(new Pickup(0, 0, PickupType.SPEED));
        game.right = true;
        double beforeBoost = game.x;
        game.tick();
        check(game.x - beforeBoost > 6 && game.speedTicks == 329, "speed boost");
        game.collect(new Pickup(0, 0, PickupType.DOUBLE_JUMP));
        game.getActionMap().get("pressed SPACE").actionPerformed(null);
        game.tick();
        game.getActionMap().get("released SPACE").actionPerformed(null);
        game.tick();
        game.getActionMap().get("pressed SPACE").actionPerformed(null);
        game.tick();
        check(game.vy < -10 && game.airJumps == 2 && !game.airJumpReady, "powered air jump");
        game.getActionMap().get("released SPACE").actionPerformed(null);
        game.getActionMap().get("pressed SPACE").actionPerformed(null);
        game.tick();
        check(game.airJumps == 2, "one air jump per takeoff");
        game.state = State.WON;
        game.restartStage();
        check(game.stageIndex == 0 && game.hearts == MAX_HEARTS, "restart after win");
        game.hearts = 1;
        game.x = game.stage.enemies.get(0).x;
        game.tick();
        check(game.hearts == 0 && game.state == State.DEAD, "final hit");
        game.setSize(WIDTH, HEIGHT);
        BufferedImage frame = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = frame.createGraphics();
        game.paint(graphics);
        graphics.dispose();
        check(frame.getRGB(0, 0) != frame.getRGB(WIDTH / 2, HEIGHT / 2), "frame renders");
        System.out.println("Regular Luigi gameplay tests passed.");
    }

    private double jumpHeight(int heldTicks) {
        reset();
        double start = y;
        double apex = y;
        getActionMap().get("pressed SPACE").actionPerformed(null);
        for (int tick = 0; tick < 60; tick++) {
            if (tick == heldTicks) getActionMap().get("released SPACE").actionPerformed(null);
            tick();
            apex = Math.min(apex, y);
        }
        return start - apex;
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
            RegularLuigi game = new RegularLuigi();
            JFrame frame = new JFrame("Regular Luigi");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);
            frame.add(game);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.addWindowFocusListener(new java.awt.event.WindowAdapter() {
                @Override public void windowLostFocus(java.awt.event.WindowEvent event) {
                    game.clearInput();
                }
            });
            frame.setVisible(true);
            game.timer.start();
            if (args.length == 1 && "--window-test".equals(args[0])) {
                Timer close = new Timer(450, event -> {
                    System.out.println("Regular Luigi opened a desktop window.");
                    System.exit(0);
                });
                close.setRepeats(false);
                close.start();
            }
        });
    }
}
