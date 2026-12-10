package com.regularluigi;

import com.regularluigi.window.Fullscreen;

import com.regularluigi.screen.GameScreen;
import javax.swing.*;
import java.awt.Dimension;
import java.awt.Insets;

/** Desktop entry point. */
public final class RegularLuigi {
    private RegularLuigi() {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            if (args.length == 1 && "--self-test".equals(args[0])) {
                try {
                    GameScreen.verifyGame();
                    System.exit(0);
                } catch (RuntimeException failure) {
                    failure.printStackTrace();
                    System.exit(1);
                }
            }
            GameScreen game = new GameScreen();
            JFrame frame = new JFrame("Regular Luigi");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(game);
            frame.pack();
            Insets border = frame.getInsets();
            frame.setMinimumSize(new Dimension(480 + border.left + border.right,
                    270 + border.top + border.bottom));
            frame.setSize(GameRules.VIEW_WIDTH + border.left + border.right,
                    GameRules.VIEW_HEIGHT + border.top + border.bottom);
            frame.setLocationRelativeTo(null);
            new Fullscreen(frame);
            frame.addWindowFocusListener(new java.awt.event.WindowAdapter() {
                @Override public void windowLostFocus(java.awt.event.WindowEvent event) {
                    game.clearInput();
                }
            });
            frame.setVisible(true);
            game.start();
            if (args.length == 1 && "--window-test".equals(args[0])) {
                Timer close = new Timer(450, event -> {
                    if (!frame.isShowing() || game.getWidth() < 480 || game.getHeight() < 270) {
                        System.err.printf("Game panel is too small: %d x %d%n",
                                game.getWidth(), game.getHeight());
                        System.exit(1);
                    }
                    Dimension windowedSize = game.getSize();
                    frame.getRootPane().getActionMap().get("toggle-fullscreen").actionPerformed(null);
                    if (!frame.isUndecorated() || !frame.getBounds().equals(
                            frame.getGraphicsConfiguration().getBounds())) {
                        System.err.println("Fullscreen did not cover the current display.");
                        System.exit(1);
                    }
                    frame.getRootPane().getActionMap().get("leave-fullscreen").actionPerformed(null);
                    if (frame.isUndecorated() || !game.getSize().equals(windowedSize)) {
                        System.err.println("Fullscreen did not restore the window size.");
                        System.exit(1);
                    }
                    System.out.printf("Regular Luigi opened a %d x %d game panel and restored it after fullscreen.%n",
                            game.getWidth(), game.getHeight());
                    System.exit(0);
                });
                close.setRepeats(false);
                close.start();
            }
        });
    }
}
