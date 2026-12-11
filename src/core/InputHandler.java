package core;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.SwingUtilities;

/** Single input route: a canceled placement never also issues a move. */
public class InputHandler extends MouseAdapter implements KeyListener {
    public int targetX = 100, targetY = 300;
    public int clickX = -1, clickY = -1;
    public boolean isPaused;
    private final GamePanel panel;

    public InputHandler() { this(null); }
    public InputHandler(GamePanel panel) { this.panel = panel; }

    @Override public void mousePressed(MouseEvent event) {
        if (panel != null) { panel.handleMousePressed(event); return; }
        if (isPaused) return;
        if (SwingUtilities.isRightMouseButton(event)) {
            targetX = event.getX(); targetY = event.getY();
        } else if (SwingUtilities.isLeftMouseButton(event)) {
            clickX = event.getX(); clickY = event.getY();
        }
    }

    @Override public void mouseReleased(MouseEvent event) {
        if (panel != null) panel.handleMouseReleased(event);
    }

    @Override public void mouseMoved(MouseEvent event) {
        if (panel != null) panel.handleMouseMoved(event.getPoint());
    }
    @Override public void mouseDragged(MouseEvent event) {
        if (panel != null) panel.handleMouseDragged(event);
    }
    @Override public void mouseExited(MouseEvent event) {
        if (panel != null) panel.handleMouseMoved(null);
    }
    @Override public void keyPressed(KeyEvent event) {
        if (panel != null) panel.handleKeyPressed(event);
        else if (event.getKeyCode() == KeyEvent.VK_ESCAPE) isPaused = !isPaused;
    }
    @Override public void keyReleased(KeyEvent event) { }
    @Override public void keyTyped(KeyEvent event) { }
}
