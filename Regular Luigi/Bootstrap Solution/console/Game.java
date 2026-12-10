import java.util.*;

/** Runs a turn-based expedition through a fixed grid. */
public final class Game {
    private static final int SIZE = 5;
    private final Tile[][] grid = new Tile[SIZE][SIZE];
    private final Player player = new Player();
    private int row;
    private int col;
    private int turns;

    private final boolean advanced;
    private int hunterRow = 4;
    private int hunterCol = 0;
    private final Enemy hunter = new Brute();
    private boolean guarding;

    private Game(Long seed) {
        advanced = seed != null;
        for (Tile[] line : grid) Arrays.setAll(line, index -> new Tile());
        grid[0][1].enemies.add(new Brute());
        grid[0][1].items.add(new Shield());
        grid[0][2].enemies.add(new Thief());
        grid[0][2].enemies.add(new Wisp());
        grid[1][0].items.add(new Potion());
        grid[1][1].wall = true;
        grid[1][2].enemies.add(new Brute());
        grid[2][0].enemies.add(new Wisp());
        grid[2][1].items.add(new Shield());
        grid[2][2].items.add(new Relic());
        grid[2][3].trap = true;
        grid[3][3].enemies.add(new Thief());
        grid[4][2].wall = true;
        if (advanced) {
            Random random = new Random(seed);
            grid[1][3].wall = random.nextBoolean();
            grid[0][3].wall = random.nextBoolean();
            grid[3][1].wall = random.nextBoolean();
            grid[0][4].items.add(new Potion());
        }
    }

    /** Configures the board and starts a session. */
    public static void main(String[] args) {
        if (args.length == 0) new Game(null).play();
        else if (args.length == 2 && "--seed".equals(args[0])) {
            try {
                new Game(Long.parseLong(args[1])).play();
            } catch (NumberFormatException invalid) {
                System.out.println("The seed must be an integer.");
            }
        } else System.out.println("Usage: java Game [--seed INTEGER]");
    }

    /** Reads one command at a time until the player wins, loses, or quits. */
    public void play() {
        System.out.println("Relic Run | Find the relic and bring it to E.");
        try (Scanner input = new Scanner(System.in)) {
            while (true) {
                showBoard();
                if (player.hp <= 0 || won()) {
                    System.out.println(won() ? "Congratulations! You escaped with the relic." : "Game over");
                    return;
                }
                System.out.print("Move [8/6/2/4] or quit [q]: ");
                if (!input.hasNextLine()) return;
                String command = input.nextLine().trim();
                if ("q".equalsIgnoreCase(command)) return;
                if (advanced && extraCommand(command)) continue;
                switch (command) {
                    case "8": move(-1, 0); break;
                    case "6": move(0, 1); break;
                    case "2": move(1, 0); break;
                    case "4": move(0, -1); break;
                    default: System.out.println("Enter 8, 6, 2, 4 or q.");
                }
            }
        }
    }

    /** Resolves occupied tiles in order and collects items after the last enemy falls. */
    private void move(int dr, int dc) {
        int nextRow = row + dr;
        int nextCol = col + dc;
        if (nextRow < 0 || nextRow >= SIZE || nextCol < 0 || nextCol >= SIZE
                || grid[nextRow][nextCol].wall) {
            System.out.println("That way is blocked.");
            return;
        }
        if (advanced && nextRow == SIZE - 1 && nextCol == SIZE - 1 && !player.relic) {
            System.out.println("The exit door opens only for the relic bearer.");
            return;
        }
        row = nextRow;
        col = nextCol;
        resolveTurn();
    }

    /** Handles the optional adventure commands. */
    private boolean extraCommand(String command) {
        switch (command) {
            case "i":
                System.out.println("Bag: " + player.shields + " shield(s), relic "
                        + (player.relic ? "found." : "missing."));
                return true;
            case "t":
                System.out.println(row == 0 && col == 0
                        ? "Guide: Head south, find the relic, and use the ladder near it."
                        : "The guide is at the starting camp.");
                return true;
            case "g":
                guarding = true;
                System.out.println("Guarding against the next enemy attack this turn.");
                resolveTurn();
                return true;
            case "l":
                if (row == 2 && col == 2) {
                    row = 4;
                    col = 3;
                } else if (row == 4 && col == 3) {
                    row = 2;
                    col = 2;
                } else {
                    System.out.println("There is no ladder here.");
                    return true;
                }
                resolveTurn();
                return true;
            default:
                return false;
        }
    }

    /** Advances enemies, resolves combat and pickups, and spends temporary guard. */
    private void resolveTurn() {
        turns++;
        if (advanced && hunter.hp > 0) advanceHunter();
        Tile tile = grid[row][col];
        if (tile.trap) {
            player.hurt(5);
            tile.trap = false;
            System.out.println("A hidden mechanism triggered a trap!");
        }
        if (advanced && hunter.hp > 0 && hunterRow == row && hunterCol == col) {
            System.out.println("A roaming brute catches up.");
            tile.enemies.add(hunter);
        }
        while (player.hp > 0 && !tile.enemies.isEmpty()) {
            Enemy enemy = tile.enemies.peek();
            if (guarding) {
                System.out.println("You block the attack.");
                guarding = false;
            } else enemy.attack(player);
            if (player.hp > 0) {
                enemy.hp -= 3;
                System.out.println("You hit the " + enemy.name + " for 3.");
                if (enemy.hp <= 0) {
                    tile.enemies.remove();
                    System.out.println("Defeated " + enemy.name + ".");
                }
            }
        }
        if (player.hp > 0) {
            for (Item item : tile.items) item.collect(player);
            tile.items.clear();
        }
        guarding = false;
    }

    /** Finds the first step along a shortest wall-free path to the player. */
    private void advanceHunter() {
        int start = hunterRow * SIZE + hunterCol;
        int target = row * SIZE + col;
        if (start == target) return;
        int[] firstStep = new int[SIZE * SIZE];
        Arrays.fill(firstStep, -1);
        firstStep[start] = start;
        Queue<Integer> frontier = new ArrayDeque<>();
        frontier.add(start);
        int[][] directions = {{-1, 0}, {0, 1}, {1, 0}, {0, -1}};
        while (!frontier.isEmpty() && firstStep[target] < 0) {
            int cell = frontier.remove();
            for (int[] direction : directions) {
                int r = cell / SIZE + direction[0];
                int c = cell % SIZE + direction[1];
                if (r < 0 || r >= SIZE || c < 0 || c >= SIZE || grid[r][c].wall) continue;
                if (!player.relic && r == SIZE - 1 && c == SIZE - 1) continue;
                int next = r * SIZE + c;
                if (firstStep[next] >= 0) continue;
                firstStep[next] = cell == start ? next : firstStep[cell];
                frontier.add(next);
            }
        }
        if (firstStep[target] >= 0) {
            hunterRow = firstStep[target] / SIZE;
            hunterCol = firstStep[target] % SIZE;
        }
    }

    private boolean won() {
        return player.hp > 0 && player.relic && row == SIZE - 1 && col == SIZE - 1;
    }

    /** Displays position, hazards, inventory, and health after each command. */
    private void showBoard() {
        System.out.printf("%nTurn %d | HP %d/%d | Shields %d | Relic %s%n",
                turns, player.hp, Player.MAX_HP, player.shields, player.relic ? "found" : "missing");
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                Tile tile = grid[r][c];
                String marker = r == row && c == col ? "@" : tile.wall ? "#"
                        : advanced && hunter.hp > 0 && r == hunterRow && c == hunterCol ? "H"
                        : !tile.enemies.isEmpty() ? "!" : !tile.items.isEmpty() ? "+"
                        : tile.trap ? "^" : r == SIZE - 1 && c == SIZE - 1 ? "E" : ".";
                System.out.print(marker + " ");
            }
            System.out.println();
        }
        System.out.println("@ you  # wall  ! enemy  + item  ^ trap  E exit");
        if (advanced) System.out.println("H hunter | i inventory, t talk, l ladder, g guard/wait");
    }

    /** Holds the encounters and loot at one coordinate. */
    private static final class Tile {
        private final Queue<Enemy> enemies = new ArrayDeque<>();
        private final List<Item> items = new ArrayList<>();
        private boolean wall;
        private boolean trap;
    }

    /** Stores health, shield charges, and the quest relic. */
    private static final class Player {
        private static final int MAX_HP = 14;
        private int hp = MAX_HP;
        private int shields;
        private boolean relic;

        private void hurt(int damage) {
            if (shields > 0) {
                shields--;
                System.out.println("A shield absorbs " + damage + " damage.");
            } else {
                hp = Math.max(0, hp - damage);
            }
        }
    }

    /** Defines the attack contract and common health for all enemies. */
    private abstract static class Enemy {
        private final String name;
        private int hp;
        private Enemy(String name, int hp) {
            this.name = name;
            this.hp = hp;
        }
        abstract void attack(Player player);
    }

    /** Lands a heavy blow every round. */
    private static final class Brute extends Enemy {
        private Brute() { super("brute", 6); }
        @Override void attack(Player player) {
            System.out.println("The brute swings for 3.");
            player.hurt(3);
        }
    }

    /** Steals a shield when possible and otherwise scratches the player. */
    private static final class Thief extends Enemy {
        private Thief() { super("thief", 3); }
        @Override void attack(Player player) {
            if (player.shields > 0) {
                player.shields--;
                System.out.println("The thief steals a shield.");
            } else {
                System.out.println("The thief scratches for 1.");
                player.hurt(1);
            }
        }
    }

    /** Drains health directly, bypassing shields. */
    private static final class Wisp extends Enemy {
        private Wisp() { super("wisp", 3); }
        @Override void attack(Player player) {
            player.hp = Math.max(0, player.hp - 2);
            System.out.println("The wisp drains 2 health through your shields.");
        }
    }

    /** Applies an item's effect when the player clears its tile. */
    private interface Item {
        void collect(Player player);
    }

    /** Restores up to six health. */
    private static final class Potion implements Item {
        @Override public void collect(Player player) {
            int restored = Math.min(6, Player.MAX_HP - player.hp);
            player.hp += restored;
            System.out.println("Potion restored " + restored + " HP.");
        }
    }

    /** Absorbs one future hit unless it is stolen first. */
    private static final class Shield implements Item {
        @Override public void collect(Player player) {
            player.shields++;
            System.out.println("Picked up a shield.");
        }
    }

    /** Unlocks the victory condition at the exit. */
    private static final class Relic implements Item {
        @Override public void collect(Player player) {
            player.relic = true;
            System.out.println("Relic found. Reach the exit.");
        }
    }
}
