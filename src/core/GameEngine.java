package core;

import javax.swing.SwingUtilities;
import javax.swing.Timer;

/** Fixed 60 Hz simulation; input, model, and rendering share Swing's EDT. */
public final class GameEngine implements Runnable {
    public static final int UPDATES_PER_SECOND = 60;
    private static final double STEP_NANOS = 1_000_000_000.0 / UPDATES_PER_SECOND;
    private final GamePanel panel;
    private final Timer timer;
    private long previousNanos;
    private double accumulator;

    public GameEngine(GamePanel panel) {
        this.panel = panel;
        timer = new Timer(8, event -> run());
        timer.setCoalesce(true);
    }

    public void start() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::start);
            return;
        }
        if (timer.isRunning()) return;
        previousNanos = System.nanoTime();
        accumulator = 0;
        timer.start();
    }

    public void stop() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::stop);
            return;
        }
        timer.stop();
    }

    @Override public void run() {
        long now = System.nanoTime();
        // Limit catch-up after window dragging, minimizing, or a debugger stop.
        accumulator += Math.min(now - previousNanos, STEP_NANOS * 5);
        previousNanos = now;
        while (accumulator >= STEP_NANOS) {
            panel.updateLogic();
            accumulator -= STEP_NANOS;
        }
        panel.repaint();
    }
}
