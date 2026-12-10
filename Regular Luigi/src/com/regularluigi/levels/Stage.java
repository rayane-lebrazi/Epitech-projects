package com.regularluigi.levels;

import com.regularluigi.pickups.Pickup;
import com.regularluigi.pickups.PickupType;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import com.regularluigi.entities.Enemy;
import com.regularluigi.entities.EnemyType;
import static com.regularluigi.GameRules.*;

/** Stage geometry and a factory for fresh level state. */
public final class Stage {
    private final String name;
    private final int width;
    private final Rectangle exit;
    private final List<Platform> platforms = new ArrayList<>();
    private final List<Pickup> pickups = new ArrayList<>();
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Platform> platformView = Collections.unmodifiableList(platforms);
    private final List<Pickup> pickupView = Collections.unmodifiableList(pickups);
    private final List<Enemy> enemyView = Collections.unmodifiableList(enemies);
    private int gemGoal;

    public String name() { return name; }
    public int width() { return width; }
    public int gemGoal() { return gemGoal; }
    public Rectangle exit() { return new Rectangle(exit); }
    public List<Platform> platforms() { return platformView; }
    public List<Pickup> pickups() { return pickupView; }
    public List<Enemy> enemies() { return enemyView; }

    private Stage(String name, int width, int[][] ground, int[][] ledges) {
        this.name = name;
        this.width = width;
        exit = new Rectangle(width - 102, 385, 54, 70);
        for (int[] span : ground) {
            platforms.add(new Platform(span[0], FLOOR, span[1] - span[0], VIEW_HEIGHT - FLOOR));
        }
        for (int[] ledge : ledges) {
            platforms.add(new Platform(ledge[0], ledge[1], ledge[2], 16));
        }
    }

    private Stage add(PickupType type, int... coordinates) {
        for (int i = 0; i < coordinates.length; i += 2) {
            pickups.add(new Pickup(coordinates[i], coordinates[i + 1], type));
            if (type == PickupType.GEM) gemGoal++;
        }
        return this;
    }

    private Stage enemy(int left, int right, EnemyType type) {
        enemies.add(Enemy.create(left, right, type));
        return this;
    }

    public static final int STAGE_COUNT = 5;

    public static Stage create(int index) {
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

}
