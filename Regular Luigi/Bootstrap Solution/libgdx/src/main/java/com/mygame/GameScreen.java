package com.mygame;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.mygame.entities.Enemy;
import com.mygame.entities.Player;
import com.mygame.managers.CollisionManager;
import com.mygame.managers.Score;

/** Loads textures and runs the rendering, input, and scoring loop. */
final class GameScreen extends ScreenAdapter {
    private static final int WIDTH = 640;
    private static final int HEIGHT = 420;
    private final String mode;
    private final FitViewport viewport = new FitViewport(WIDTH, HEIGHT, new OrthographicCamera());
    private final Player player = new Player();
    private final Enemy enemy = new Enemy();
    private final Rectangle obstacle = new Rectangle(405, 145, 60, 130);
    private final CollisionManager collisions = new CollisionManager();
    private final Score score = new Score();
    private SpriteBatch batch;
    private BitmapFont font;
    private Texture playerTexture;
    private Texture enemyTexture;
    private Texture obstacleTexture;
    private float smokeSeconds;
    private boolean smokeCollision;

    GameScreen(String mode) { this.mode = mode; }

    @Override public void show() {
        if (mode.equals("--blank")) return;
        batch = new SpriteBatch();
        font = new BitmapFont();
        playerTexture = load("player.png");
        enemyTexture = load("enemy.png");
        obstacleTexture = load("obstacle.png");
    }

    private Texture load(String name) {
        return new Texture(Gdx.files.classpath("assets/" + name));
    }

    @Override public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override public void render(float delta) {
        boolean blank = mode.equals("--blank");
        boolean spriteOnly = mode.equals("--sprite");
        boolean smoke = mode.equals("--smoke");
        Gdx.gl.glClearColor(blank ? 0 : 0.06f, blank ? 0 : 0.09f, blank ? 0 : 0.15f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) Gdx.app.exit();
        if (blank) return;

        if (!spriteOnly) {
            float step = Math.min(delta, 0.05f);
            int x = smoke ? 1 : key(Input.Keys.RIGHT) - key(Input.Keys.LEFT);
            int y = key(Input.Keys.UP) - key(Input.Keys.DOWN);
            boolean hit = player.move(x, y, step, obstacle, WIDTH, HEIGHT);
            collisions.update(hit);
            enemy.update(step, WIDTH);
            score.update(delta);
            if (smoke) {
                smokeCollision |= hit;
                smokeSeconds += delta;
                if (smokeSeconds >= 1.2f) {
                    if (!smokeCollision || score.points() < 1 || enemy.bounds.x <= 35
                            || player.bounds.overlaps(obstacle)) {
                        throw new IllegalStateException("LibGDX smoke check failed.");
                    }
                    System.out.println("LibGDX smoke check passed.");
                    Gdx.app.exit();
                }
            }
        }

        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        if (!spriteOnly) {
            draw(obstacleTexture, obstacle);
            draw(enemyTexture, enemy.bounds);
            font.draw(batch, "Score: " + score.points(), 16, HEIGHT - 16);
        }
        draw(playerTexture, player.bounds);
        batch.end();
    }

    private static int key(int code) { return Gdx.input.isKeyPressed(code) ? 1 : 0; }

    private void draw(Texture texture, Rectangle bounds) {
        batch.draw(texture, bounds.x, bounds.y, bounds.width, bounds.height);
    }

    @Override public void dispose() {
        if (batch == null) return;
        playerTexture.dispose();
        enemyTexture.dispose();
        obstacleTexture.dispose();
        font.dispose();
        batch.dispose();
    }
}
