package com.regularluigi.window;

import java.awt.Frame;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JRootPane;
import javax.swing.KeyStroke;

/** Toggles a borderless window on the current monitor and restores the previous window. */
public final class Fullscreen {
    private final JFrame frame;
    private Rectangle windowedBounds;
    private int windowedState;

    public Fullscreen(JFrame frame) {
        this.frame = frame;
        bind("F11", "toggle-fullscreen", this::toggle);
        bind("ESCAPE", "leave-fullscreen", () -> {
            if (windowedBounds != null) toggle();
        });
    }

    private void bind(String key, String name, Runnable action) {
        JRootPane pane = frame.getRootPane();
        pane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), name);
        pane.getActionMap().put(name, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }

    private void toggle() {
        boolean entering = windowedBounds == null;
        Rectangle display = frame.getGraphicsConfiguration().getBounds();
        if (entering) {
            windowedBounds = frame.getBounds();
            windowedState = frame.getExtendedState();
        }
        // Swing requires disposing the native peer before changing decorations.
        frame.dispose();
        frame.setExtendedState(Frame.NORMAL);
        frame.setUndecorated(entering);
        frame.setBounds(entering ? display : windowedBounds);
        if (!entering) {
            frame.setExtendedState(windowedState);
            windowedBounds = null;
        }
        frame.setVisible(true);
        frame.validate();
    }
}
