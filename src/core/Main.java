package core;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

public final class Main {
    private Main() { }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("Kingdom of Light - Knight Trial");
            GamePanel panel = new GamePanel();
            window.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            window.setResizable(false);
            window.setContentPane(panel);
            window.pack();
            window.setLocationRelativeTo(null);
            window.addWindowListener(new WindowAdapter() {
                @Override public void windowClosed(WindowEvent event) { panel.stopGame(); }
            });
            window.setVisible(true);
            panel.startGame();
        });
    }
}
