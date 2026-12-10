REGULAR LUIGI

Double-click Play Regular Luigi.bat on Windows.
From a terminal in this folder, run java -jar "Regular Luigi.jar".
Requires Java 8 or newer. No external libraries are needed.

Main menu: Enter or click Play
Menu navigation: Up/Down and Enter, or click a button
P: pause or resume during a run

A / D or Left / Right: move
Space or Up: tap for a short jump or hold for a higher jump
Down or S: fast-fall while airborne
R: retry the current stage, or start over after clearing the game
Enter: continue after clearing a stage

Collect every gem and stomp at least one enemy in each of the five stages.
The exit door turns green when both goals are complete. Purple armored enemies
take two stomps. Side contact costs a heart, knocks you away, and briefly
makes you immune. Walking into a pit ends the run immediately.

Pink + restores a heart, up to three. Blue S blocks one hit.
Purple ^ powers up your next three jumps. Hearts carry between stages.
Retrying a stage restores all three hearts and resets that stage.

Source code starts at src/com/regularluigi/RegularLuigi.java.

Java source folders (under src/com/regularluigi)

  movement   PlayerMovement handles walking, jumps, dive, knockback, and boosts.
             EnemyMovement handles patrol bounds and pursuit.
  input      GameInput handles keyboard and mouse controls.
  collision  CollisionManager finds platform landings.
  combat     CombatResolver handles stomps and enemy contact.
  entities   Player owns health and power-ups. Enemy and its subclasses define
             enemy types and movement behavior.
  pickups    Pickup and PickupType describe gems, hearts, and power-ups.
  progress   Score tracks gems and the defeated-enemy requirement.
  levels     Stage and Platform describe the five maps.
  rendering  WorldRenderer draws the HUD, terrain, and characters.
             TrailArtwork, EnemySprites, and ResourcePack supply the artwork.
  menus      GameMenu draws and handles title, pause, defeat, and victory menus.
  screen     GameScreen runs the update loop, coordinates the other packages,
             and holds the built-in gameplay checks.
  window     Fullscreen restores and switches window modes.

Source pointers for the defense (current file and line)
  Abstraction        entities/Enemy.java:8 and :46
  Inheritance        entities/GroundEnemy.java:4, Flyer.java:6, Chaser.java:6
  Polymorphism       screen/GameScreen.java:96, entities/Enemy.java:41 and :43
  Encapsulation      entities/Enemy.java:12 and :35, pickups/Pickup.java:14
  Fullscreen         window/Fullscreen.java:20 and :36, screen/GameScreen.java:133
  Player jump physics movement/PlayerMovement.java:44 and :84
  HUD rendering      rendering/WorldRenderer.java:130

To compile the source in PowerShell with a JDK, from this folder:
  $files = Get-ChildItem src -Recurse -Filter *.java | ForEach-Object FullName
  javac -encoding UTF-8 -d build $files
  java -cp "build;Regular Luigi.jar" com.regularluigi.RegularLuigi

Pickup and HUD icons from Raven Fantasy Icons by Clockwork Raven Studios.
https://clockworkraven.itch.io/raven-fantasy-icons
The six game icons are in src/assets/raven and inside the JAR.
See the author's terms before using the free pack in a monetized release.

Tempest Canopy and Stormkeep introduce winged enemies that bob in the air
and red chasers that pursue nearby grounded players within their territory.
New power-ups in those stages: a boot briefly boosts run speed, and the green
arrow grants three air jumps, limited to one extra jump per takeoff.

Enemy walk sprites from Tiny RPG Character Asset Pack 02 by Zerie.
https://zerie.itch.io/tiny-rpg-character-asset-pack-02
The two walk sheets are in src/assets/tiny-rpg and inside the JAR.


OOP in the game
- Abstraction: Enemy defines a shared API and requires subclasses to implement updatePosition.
- Inheritance: GroundEnemy, Flyer and Chaser extend Enemy and share its patrol and animation code.
- Polymorphism: GameScreen calls move on an Enemy; the actual subclass chooses how it moves.
- Encapsulation: Player and Enemy keep changing state private. Pickup prevents duplicate
  collection. Stage exposes read-only lists, immutable platforms and a copy of the exit.

F11: toggle fullscreen. Esc: return to the window.

This repository uses the runnable JAR for its artwork when recompiling.
