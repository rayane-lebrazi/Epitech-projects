package com.regularluigi;

import com.regularluigi.screen.GameScreen;
import javax.swing.*;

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
            frame.setResizable(false);
            frame.add(game);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.addWindowFocusListener(new java.awt.event.WindowAdapter() {
                @Override public void windowLostFocus(java.awt.event.WindowEvent event) {
                    game.clearInput();
                }
            });
            frame.setVisible(true);
            game.start();
            if (args.length == 1 && "--window-test".equals(args[0])) {
                Timer close = new Timer(450, event -> {
                    System.out.println("Regular Luigi opened a desktop window.");
                    System.exit(0);
                });
                close.setRepeats(false);
                close.start();
            }
        });
    }
}
