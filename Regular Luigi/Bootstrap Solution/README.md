# Epitech 2D Game bootstrap

This submission contains three independent Java projects. Use a JDK 21 and Maven 3.9 for the graphical projects. Import each graphical project's pom.xml into IntelliJ, Eclipse or VS Code as a Maven project. The first Maven run downloads the libraries and platform dependencies.

## 1. Console game | Relic Run

From this directory, run:

```text
cd console
javac Game.java
java Game
java Game --seed 42
```

Move with 8 (up), 6 (right), 2 (down), and 4 (left). Press Enter after each command. Enter q to quit. Bring the relic to E to win. Zero HP ends the session. The map, turn count, health, shield count and relic status are shown after each command.

On entering an occupied cell, each enemy attacks and the player retaliates until the enemy falls. Multiple enemies are resolved in arrival order. Survive them all to collect every item on the cell.

| Enemy | Behavior |
| --- | --- |
| Brute | Takes two hits to defeat and deals 3 damage per round. |
| Thief | Steals a shield or deals 1 damage when the bag is empty. |
| Wisp | Drains 2 HP directly, ignoring shields. |

| Item | Effect |
| --- | --- |
| Potion | Restores up to 6 HP, capped at maximum health. |
| Shield | Absorbs one hit from a regular attack or trap. |
| Relic | Enables victory at the exit. |

A winning route on the fixed board is 2, 2, 6, 6, 6, 2, 6, 2. For a defeat, try 6, 6, 2. The optional seeded mode varies selected walls reproducibly, adds a relic-locked door and a ladder shortcut, and gives a roaming brute a shortest-path search. Use i to inspect inventory, t to talk to the guide at camp, l on either ladder endpoint, and g to wait while guarding against the first enemy attack that turn.

## 2. JavaFX walkthrough | Relic Patrol

From the submission directory:

```text
cd javafx
mvn javafx:run
mvn javafx:run "-Djavafx.args=--blank"
mvn javafx:run "-Djavafx.args=--sprite"
mvn javafx:run "-Djavafx.args=--smoke"
```

The blank mode opens the Scene and Pane. Sprite mode adds the player at a fixed position. The full app starts at a menu. Use ZQSD or the arrow keys to move. Collect the relic and contact the patrol three times to clear the round. The HUD tracks health, enemy health, and score. Entity owns image data, screen coordinates, and the update contract. Keyboard tracks held keys and App advances the actors at 60 simulation ticks per second. The scene is built in Java.

See [OpenJFX setup and IDE guides](https://openjfx.io/openjfx-docs/) for JavaFX setup. Set JAVA_HOME to the JDK installation directory when your IDE or Maven needs it.

## 3. LibGDX exercises | MyFirstLibGDXGame

From the submission directory:

```text
cd libgdx
mvn compile exec:java
mvn compile exec:java "-Dexec.args=--blank"
mvn compile exec:java "-Dexec.args=--sprite"
mvn compile exec:java "-Dexec.args=--smoke"
```

1. The desktop-only Maven project uses package com.mygame and an LWJGL3 launcher. Blank mode opens a black window.
2. MyFirstLibGDXGame delegates lifecycle and rendering to GameScreen.
3. Sprite mode loads a PNG and draws it at the center. The screen loads resources in show, renders each frame, and releases textures, font, and batch in dispose.
4. Arrow keys move the Player sprite.
5. The fixed obstacle stops movement. A new contact logs a collision in the terminal.
6. Enemy patrols horizontally and reverses at either edge.
7. Score adds a point per elapsed second and appears in the upper-left corner.
8. The entities and managers packages separate the actors, score, and collision tracking.

Press Escape to close. The included Maven project is configured by hand. The setup tool described in the exercise is available through the [official GDX-Liftoff guide](https://libgdx.com/wiki/start/project-generation).
