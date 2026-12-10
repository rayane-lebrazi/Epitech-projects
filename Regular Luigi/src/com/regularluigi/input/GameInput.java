package com.regularluigi.input;

import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntPredicate;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/** Maps Swing events to held controls and a one-shot jump request. */
public final class GameInput {
    private final JComponent component;
    private final IntPredicate menuArrow;
    private final Set<String> jumpKeys = new HashSet<>();
    private final Set<String> downKeys = new HashSet<>();
    private boolean left, right, jumpRequested;

    public GameInput(JComponent component, IntPredicate menuArrow) {
        this.component = component;
        this.menuArrow = menuArrow;
        bindMove("LEFT", true);
        bindMove("A", true);
        bindMove("RIGHT", false);
        bindMove("D", false);
        bindJump("SPACE");
        bindJump("UP");
        bind("pressed DOWN", () -> {
            if (!menuArrow.test(1)) downKeys.add("DOWN");
        });
        bind("released DOWN", () -> downKeys.remove("DOWN"));
        bind("pressed S", () -> downKeys.add("S"));
        bind("released S", () -> downKeys.remove("S"));
    }

    public int direction() { return (right ? 1 : 0) - (left ? 1 : 0); }
    public boolean jumpHeld() { return !jumpKeys.isEmpty(); }
    public boolean diveHeld() { return !downKeys.isEmpty(); }

    public boolean consumeJump() {
        boolean requested = jumpRequested;
        jumpRequested = false;
        return requested;
    }

    public void clear() {
        left = right = jumpRequested = false;
        jumpKeys.clear();
        downKeys.clear();
    }

    public void bind(String stroke, Runnable task) {
        component.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(stroke), stroke);
        component.getActionMap().put(stroke, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) {
                task.run();
            }
        });
    }

    public void bindPointer(Consumer<Point> hover, Consumer<Point> click) {
        MouseAdapter listener = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent event) { hover.accept(event.getPoint()); }

            @Override public void mouseClicked(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event)) click.accept(event.getPoint());
            }
        };
        component.addMouseListener(listener);
        component.addMouseMotionListener(listener);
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
            if ("UP".equals(key) && menuArrow.test(-1)) return;
            if (jumpKeys.isEmpty()) jumpRequested = true;
            jumpKeys.add(key);
        });
        bind("released " + key, () -> jumpKeys.remove(key));
    }
}
