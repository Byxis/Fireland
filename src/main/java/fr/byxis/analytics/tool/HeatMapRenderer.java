package fr.byxis.analytics.tool;

import fr.byxis.analytics.LogEntry;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Draw the heatmaps of analytics events over a scanned map.
 *
 * <p>A heatmap is built in three steps. Each event adds a small, very transparent white blur to a layer,
 * so the opacity of a pixel grows with the number of events around it. That opacity is then turned into
 * a colour, from blue for few events to red for many. Finally the coloured layer is blended over the map.</p>
 */
public class HeatMapRenderer
{
    private static final float POINT_RADIUS_BLOCKS = 15.0f;
    private static final float MIN_POINT_RADIUS = 3.0f;
    private static final float POINT_OPACITY = 0.1f;
    private static final float[] POINT_FRACTIONS = {0.0f, 1.0f};
    private static final Color[] POINT_COLORS = {new Color(1.0f, 1.0f, 1.0f, POINT_OPACITY), new Color(1.0f, 1.0f, 1.0f, 0.0f)};
    private static final float OVERLAY_OPACITY = 0.7f;
    private static final int MAX_HEAT_ALPHA = 200;
    private static final float COLDEST_HUE = 0.7f;

    /**
     * Draw the events over a scanned map and save the result.
     *
     * @param _baseImageFile the scanned map, as written by {@link AsyncMapScanner}
     * @param _entries       the events to draw
     * @param _outputFile    where the heatmap PNG is written
     * @param _area          the configured area, whose zoom is found from the size of the map
     * @throws IOException if the map cannot be read, if it does not match the area, or if the heatmap
     *                     cannot be written
     */
    public void generateHeatmap(File _baseImageFile, List<LogEntry> _entries, File _outputFile, MapArea _area) throws IOException
    {
        BufferedImage base = ImageIO.read(_baseImageFile);
        if (base == null)
        {
            throw new IOException("Unreadable base image: " + _baseImageFile.getAbsolutePath());
        }
        MapArea area = _area.matchImage(base.getWidth(), base.getHeight())
                .orElseThrow(() -> new IOException("The map was scanned with other analytics.map settings, scan it again: "
                        + _baseImageFile.getAbsolutePath()));

        BufferedImage heatLayer = new BufferedImage(base.getWidth(), base.getHeight(), BufferedImage.TYPE_INT_ARGB);
        drawHeatPoints(heatLayer, _entries, area);
        colorize(heatLayer);
        blend(base, heatLayer);
        ImageIO.write(base, "png", _outputFile);
    }

    private static void drawHeatPoints(BufferedImage _layer, List<LogEntry> _entries, MapArea _area)
    {
        Graphics2D graphics = _layer.createGraphics();
        float radius = Math.max(MIN_POINT_RADIUS, _area.toPixels(POINT_RADIUS_BLOCKS));
        int size = (int) Math.ceil(radius * 2);
        for (LogEntry entry : _entries)
        {
            int px = _area.toPixelX(entry.getBlockX());
            int py = _area.toPixelY(entry.getBlockZ());
            if (px >= 0 && px < _layer.getWidth() && py >= 0 && py < _layer.getHeight())
            {
                graphics.setPaint(new RadialGradientPaint(px, py, radius, POINT_FRACTIONS, POINT_COLORS));
                graphics.fillOval((int) Math.floor(px - radius), (int) Math.floor(py - radius), size, size);
            }
        }
        graphics.dispose();
    }

    private static void colorize(BufferedImage _heatLayer)
    {
        for (int x = 0; x < _heatLayer.getWidth(); x++)
        {
            for (int y = 0; y < _heatLayer.getHeight(); y++)
            {
                int heat = _heatLayer.getRGB(x, y) >>> 24;
                if (heat > 0)
                {
                    _heatLayer.setRGB(x, y, heatColor(heat));
                }
            }
        }
    }

    private static int heatColor(int _heat)
    {
        float hue = (1.0f - _heat / 255.0f) * COLDEST_HUE;
        int rgb = Color.HSBtoRGB(hue, 1.0f, 1.0f) & 0x00FFFFFF;
        int alpha = Math.min(MAX_HEAT_ALPHA, _heat * 2);
        return alpha << 24 | rgb;
    }

    private static void blend(BufferedImage _base, BufferedImage _overlay)
    {
        Graphics2D graphics = _base.createGraphics();
        graphics.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, OVERLAY_OPACITY));
        graphics.drawImage(_overlay, 0, 0, null);
        graphics.dispose();
    }
}
