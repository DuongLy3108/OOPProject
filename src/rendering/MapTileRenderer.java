package rendering;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import managers.CampaignStage;
import managers.GridManager;

/** Loads and draws the 2-tile checkerboard textures for each campaign map theme. */
public final class MapTileRenderer {
    private static final BufferedImage[] MAP_1_TILES = {
            loadTile("/res/tile/map-1/grass-tile-1.png", GridManager.CELL_SIZE),
            loadTile("/res/tile/map-1/grass-tile-2.png", GridManager.CELL_SIZE)
    };
    private static final BufferedImage[] MAP_2_TILES = {
            loadTile("/res/tile/map-2/brick-tile-1.jpg", GridManager.CELL_SIZE),
            loadTile("/res/tile/map-2/brick-tile-2.jpg", GridManager.CELL_SIZE)
    };
    private static final BufferedImage[] MAP_3_TILES = {
            loadTile("/res/tile/map-3/soil-tile-1.png", GridManager.CELL_SIZE),
            loadTile("/res/tile/map-3/soil-tile-2.png", GridManager.CELL_SIZE)
    };

    private MapTileRenderer() { }

    public static void drawTile(Graphics2D g, CampaignStage.Theme theme, int row, int col, int x, int y, int size) {
        CampaignStage.Theme effectiveTheme = theme != null ? theme : CampaignStage.Theme.FOREST;
        int index = Math.floorMod(row + col, 2);
        BufferedImage tile = tilesForTheme(effectiveTheme)[index];
        if (tile != null) {
            g.drawImage(tile, x, y, size, size, null);
            return;
        }
        g.setColor(fallbackColor(effectiveTheme, index == 0));
        g.fillRect(x, y, size, size);
    }

    private static BufferedImage[] tilesForTheme(CampaignStage.Theme theme) {
        return switch (theme) {
            case FOREST -> MAP_1_TILES;
            case GATE -> MAP_2_TILES;
            case DUNGEON -> MAP_3_TILES;
        };
    }

    private static Color fallbackColor(CampaignStage.Theme theme, boolean light) {
        return switch (theme) {
            case FOREST -> light ? new Color(104, 178, 71) : new Color(86, 156, 55);
            case GATE -> light ? new Color(114, 104, 89) : new Color(94, 85, 73);
            case DUNGEON -> light ? new Color(71, 61, 82) : new Color(55, 48, 65);
        };
    }

    private static BufferedImage loadTile(String resource, int targetSize) {
        try (InputStream stream = MapTileRenderer.class.getResourceAsStream(resource)) {
            if (stream == null) {
                System.err.println("Missing tile resource: " + resource);
                return null;
            }
            BufferedImage raw = ImageIO.read(stream);
            if (raw == null) {
                return null;
            }
            return scaleToSize(raw, targetSize, targetSize);
        } catch (IOException exception) {
            System.err.println("Cannot load " + resource + ": " + exception.getMessage());
            return null;
        }
    }

    private static BufferedImage scaleToSize(BufferedImage src, int targetW, int targetH) {
        if (src.getWidth() == targetW && src.getHeight() == targetH) {
            return src;
        }
        BufferedImage current = src;
        int w = src.getWidth();
        int h = src.getHeight();
        // Step down by at most 2x per pass so bilinear sampling covers all source pixels cleanly.
        while (w / 2 >= targetW && h / 2 >= targetH) {
            int nextW = Math.max(targetW, w / 2);
            int nextH = Math.max(targetH, h / 2);
            current = resizePass(current, nextW, nextH);
            w = nextW;
            h = nextH;
        }
        if (w != targetW || h != targetH) {
            current = resizePass(current, targetW, targetH);
        }
        return current;
    }

    private static BufferedImage resizePass(BufferedImage src, int targetW, int targetH) {
        BufferedImage dst = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = dst.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(src, 0, 0, targetW, targetH, null);
        } finally {
            g2.dispose();
        }
        return dst;
    }
}
