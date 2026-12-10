package com.mygame.fx;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/** Launches the JavaFX walkthrough and its optional combat and collection demo. */
public final class App extends Application {
    static final int WIDTH = 640;
    static final int HEIGHT = 420;
    private static final double TICK = 1.0 / 60;
    private Scene scene;
    private Pane pane;
    private Keyboard keyboard;
    private AnimationTimer timer;
    private Entity relic;
    private Patrol enemy;
    private Player player;
    private int score;
    private int health;
    private double cooldown;
    private final Label hud = new Label();

    @Override public void start(Stage stage) {
        pane = new Pane();
        pane.setStyle("-fx-background-color: #141e32;");
        scene = new Scene(pane, WIDTH, HEIGHT);
        stage.setTitle("Relic Patrol | JavaFX");
        stage.setResizable(false);
        stage.setScene(scene);
        keyboard = new Keyboard(scene);
        if (getParameters().getRaw().contains("--blank")) { stage.show(); return; }
        stage.show();
        if (getParameters().getRaw().contains("--smoke")) {
            startRound();
            verifySmoke();
        } else if (getParameters().getRaw().contains("--sprite")) {
            pane.getChildren().add(new Player(keyboard, 70, 210).sprite);
        } else {
            menu("Relic Patrol", "Collect the relic and defeat the patrol. ZQSD or arrow keys.");
        }
    }

    private void verifySmoke() {
        javafx.scene.input.KeyEvent press = new javafx.scene.input.KeyEvent(
                javafx.scene.input.KeyEvent.KEY_PRESSED, "d", "d",
                javafx.scene.input.KeyCode.D, false, false, false, false);
        javafx.event.Event.fireEvent(scene, press);
        javafx.animation.PauseTransition check = new javafx.animation.PauseTransition(
                javafx.util.Duration.millis(450));
        check.setOnFinished(event -> {
            if (enemy.getPosition().getX() <= 260 || player.getPosition().getX() <= 70
                    || player.sprite.getScene() != scene) {
                System.err.println("JavaFX smoke check failed.");
                System.exit(1);
            }
            System.out.println("JavaFX smoke check passed.");
            Platform.exit();
        });
        check.play();
    }

    private void menu(String title, String description) {
        if (timer != null) timer.stop();
        Label heading = new Label(title);
        heading.setStyle("-fx-font-size: 30; -fx-text-fill: white;");
        Label detail = new Label(description);
        detail.setStyle("-fx-text-fill: #d7e3fc;");
        Button start = new Button("Play");
        start.setOnAction(event -> startRound());
        VBox box = new VBox(14, heading, detail, start);
        box.relocate(70, 120);
        pane.getChildren().setAll(box);
    }

    /** Resets the arena and starts a fixed 60 Hz update loop. */
    private void startRound() {
        score = 0;
        health = 4;
        cooldown = 0;
        player = new Player(keyboard, 70, 210);
        enemy = new Patrol(260, 210);
        relic = new Entity("/relic.png", 525, 315) {
            @Override void update(double seconds) { }
        };
        hud.setStyle("-fx-text-fill: white; -fx-font-size: 16;");
        hud.relocate(18, 14);
        updateHud();
        pane.getChildren().setAll(hud, relic.sprite, enemy.sprite, player.sprite);
        pane.requestFocus();
        timer = new AnimationTimer() {
            private long last;
            private double elapsed;

            @Override public void handle(long now) {
                if (last != 0) elapsed += Math.min(0.1, (now - last) / 1_000_000_000.0);
                last = now;
                while (elapsed >= TICK) {
                    elapsed -= TICK;
                    if (tick()) break;
                }
            }
        };
        timer.start();
    }

    /** Handles movement, contact combat, pickup, and the end of the round. */
    private boolean tick() {
        player.update(TICK);
        if (enemy.health > 0) {
            enemy.update(TICK);
            cooldown = Math.max(0, cooldown - TICK);
            if (cooldown == 0 && touches(enemy)) {
                health--;
                enemy.health--;
                cooldown = 0.55;
                if (enemy.health == 0) {
                    score += 200;
                    pane.getChildren().remove(enemy.sprite);
                }
            }
        }
        if (relic.sprite.getParent() != null && touches(relic)) {
            pane.getChildren().remove(relic.sprite);
            score += 100;
        }
        updateHud();
        if (score == 300 || health == 0) {
            menu(health == 0 ? "Game over" : "Patrol cleared", "Final score  " + score);
            return true;
        }
        return false;
    }

    private boolean touches(Entity entity) {
        return player.sprite.getBoundsInParent().intersects(entity.sprite.getBoundsInParent());
    }

    private void updateHud() {
        hud.setText("Health " + health + "    Patrol " + enemy.health + "    Score " + score);
    }

    @Override public void stop() {
        if (timer != null) timer.stop();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
