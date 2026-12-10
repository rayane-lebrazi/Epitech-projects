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

Java package layout:
  screen: GameScreen, enemy sprites and pickup artwork
  entities: Player, Enemy, Flyer, Chaser, Pickup and type enums
  managers: platform collision and stage score
  levels: stage definitions and geometry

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

Review copy: the runnable JAR provides the resources. The original game
keeps its selected PNG sources and downloaded packs.

F11 toggles fullscreen. Esc returns to windowed mode.
