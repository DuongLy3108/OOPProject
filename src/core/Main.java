package core;

import java.awt.CardLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public final class Main {
    private Main() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("Kingdom of Freedom");
            CardLayout cardLayout = new CardLayout();
            JPanel container = new JPanel(cardLayout);

            GamePanel panel = new GamePanel();
            boolean[] gameStarted = { false };

            StartPanel startPanel = new StartPanel(() -> {
                panel.startCampaign();
                cardLayout.show(container, "GAME");
                if (!gameStarted[0]) {
                    panel.startGame();
                    gameStarted[0] = true;
                }
                panel.requestFocusInWindow();
            });

            container.add(startPanel, "START");
            container.add(panel, "GAME");

            window.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            window.setResizable(false);
            window.setContentPane(container);
            window.pack();
            window.setLocationRelativeTo(null);
            window.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent event) {
                    if (gameStarted[0]) {
                        panel.stopGame();
                    }
                }
            });
            window.setVisible(true);
            startPanel.requestFocusInWindow();
        });
    }
}