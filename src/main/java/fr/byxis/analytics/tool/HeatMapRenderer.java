package fr.byxis.analytics.tool;

import fr.byxis.analytics.LogEntry;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.bukkit.Material;
import org.bukkit.World;

/**
 * Draw the map pixels of the world scan, and the heatmaps of analytics events over a scanned map.
 *
 * <p>A heatmap is built in three steps. Each event adds a small, very transparent white blur to a layer,
 * so the opacity of a pixel grows with the number of events around it. That opacity is then turned into
 * a colour, from blue for few events to red for many. Finally the coloured layer is blended over the map.</p>
 */
public class HeatMapRenderer
{
    private static final Map<Material, Color> EXACT_COLORS = new EnumMap<>(Map.of(
            Material.WATER, new Color(64, 64, 255),
            Material.LAVA, new Color(255, 100, 0),
            Material.SNOW, Color.WHITE,
            Material.SNOW_BLOCK, Color.WHITE));
    private static final List<Map.Entry<String, Color>> NAME_COLORS = List.of(
            Map.entry("GRASS", new Color(100, 160, 60)),
            Map.entry("SAND", new Color(240, 240, 180)),
            Map.entry("STONE", new Color(120, 120, 120)),
            Map.entry("DEEPSLATE", new Color(120, 120, 120)),
            Map.entry("LEAVES", new Color(40, 100, 20)));
    private static final Color DEFAULT_COLOR = new Color(50, 50, 50);

    private static final float POINT_RADIUS = 15.0f;
    private static final float POINT_OPACITY = 0.1f;
    private static final float[] POINT_FRACTIONS = {0.0f, 1.0f};
    private static final Color[] POINT_COLORS = {new Color(1.0f, 1.0f, 1.0f, POINT_OPACITY), new Color(1.0f, 1.0f, 1.0f, 0.0f)};
    private static final float OVERLAY_OPACITY = 0.7f;
    private static final int MAX_HEAT_ALPHA = 200;
    private static final float COLDEST_HUE = 0.7f;

    /**
     * Colour one pixel of the map with the highest block found in a column of the world.
     * A column with no block between the two heights is drawn black.
     *
     * @param _image the map image
     * @param _x     the X coordinate of the column in the world
     * @param _z     the Z coordinate of the column in the world
     * @param _world the scanned world
     * @param _minX  the X coordinate drawn at the left edge of the image
     * @param _minZ  the Z coordinate drawn at the top edge of the image
     * @param _yMax  the height where the search starts, going down
     * @param _yMin  the lowest height searched
     */
    public void drawBlockPixel(BufferedImage _image, int _x, int _z, World _world, int _minX, int _minZ, int _yMax, int _yMin)
    {
        int px = _x - _minX;
        int py = _z - _minZ;
        if (px < 0 || py < 0 || px >= _image.getWidth() || py >= _image.getHeight())
        {
            return;
        }

        Material surface = findSurface(_world, _x, _z, _yMax, _yMin);
        Color color = surface == null ? Color.BLACK : getBlockColor(surface);
        _image.setRGB(px, py, color.getRGB());
    }

    private static Material findSurface(World _world, int _x, int _z, int _yMax, int _yMin)
    {
        for (int y = _yMax; y >= _yMin; y--)
        {
            Material material = _world.getType(_x, y, _z);
            if (material != Material.AIR && material != Material.CAVE_AIR)
            {
                return material;
            }
        }
        return null;
    }

    private static Color getBlockColor(Material _material)
    {
        Color exact = EXACT_COLORS.get(_material);
        if (exact != null)
        {
            return exact;
        }
        String name = _material.name();
        for (Map.Entry<String, Color> rule : NAME_COLORS)
        {
            if (name.contains(rule.getKey()))
            {
                return rule.getValue();
            }
        }
        return DEFAULT_COLOR;
    }

    /**
     * Draw the events over a scanned map and save the result.
     *
     * @param _baseImageFile the scanned map, as written by {@link AsyncMapScanner}
     * @param _entries       the events to draw
     * @param _outputFile    where the heatmap PNG is written
     * @param _minX          the X coordinate drawn at the left edge of the map
     * @param _minZ          the Z coordinate drawn at the top edge of the map
     * @throws IOException if the map cannot be read or the heatmap cannot be written
     */
    public void generateHeatmap(File _baseImageFile, List<LogEntry> _entries, File _outputFile, int _minX, int _minZ)
            throws IOException
    {
        BufferedImage base = ImageIO.read(_baseImageFile);
        if (base == null)
        {
            throw new IOException("Unreadable base image: " + _baseImageFile.getAbsolutePath());
        }

        BufferedImage heatLayer = new BufferedImage(base.getWidth(), base.getHeight(), BufferedImage.TYPE_INT_ARGB);
        drawHeatPoints(heatLayer, _entries, _minX, _minZ);
        blend(base, colorize(heatLayer));
        ImageIO.write(base, "png", _outputFile);
    }

    private static void drawHeatPoints(BufferedImage _layer, List<LogEntry> _entries, int _minX, int _minZ)
    {
        Graphics2D graphics = _layer.createGraphics();
        int size = (int) (POINT_RADIUS * 2);
        for (LogEntry entry : _entries)
        {
            int px = entry.getBlockX() - _minX;
            int py = entry.getBlockZ() - _minZ;
            if (px >= 0 && px < _layer.getWidth() && py >= 0 && py < _layer.getHeight())
            {
                graphics.setPaint(new RadialGradientPaint(px, py, POINT_RADIUS, POINT_FRACTIONS, POINT_COLORS));
                graphics.fillOval((int) (px - POINT_RADIUS), (int) (py - POINT_RADIUS), size, size);
            }
        }
        graphics.dispose();
    }

    private static BufferedImage colorize(BufferedImage _heatLayer)
    {
        int width = _heatLayer.getWidth();
        int height = _heatLayer.getHeight();
        BufferedImage colorized = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < width; x++)
        {
            for (int y = 0; y < height; y++)
            {
                int heat = _heatLayer.getRGB(x, y) >>> 24;
                if (heat > 0)
                {
                    colorized.setRGB(x, y, heatColor(heat));
                }
            }
        }
        return colorized;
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
