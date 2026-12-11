package tests;

import core.GamePanel;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

/** Optional offscreen capture of an ordinary, reproducible play session. */
public final class GamePreview {
    private GamePreview() { }

    public static void main(String[] args) throws Exception {
        Path output = Path.of(args.length == 0 ? "build/hero-preview.png" : args[0]).toAbsolutePath();
        Files.createDirectories(output.getParent());
        SwingUtilities.invokeAndWait(() -> {
            GamePanel panel = new GamePanel();
            panel.setSize(panel.getPreferredSize());
            panel.getWorld().placeMage(1, 1);
            panel.getWorld().moveLeadTo(490, 330);
            for (int tick = 0; tick < 360; tick++) panel.updateLogic();
            panel.getWorld().placeArcher(2, 1);
            panel.getWorld().placeWarrior(3, 2);
            for (int tick = 0; tick < 120; tick++) panel.updateLogic();
            BufferedImage image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = image.createGraphics();
            try {
                panel.paint(graphics);
                ImageIO.write(image, "png", output.toFile());
            } catch (java.io.IOException exception) {
                throw new java.io.UncheckedIOException(exception);
            } finally { graphics.dispose(); }
        });
        System.out.println("Saved " + output);
    }
}
