package fr.byxis.fireland.analytics.map;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Color;
import org.bukkit.Material;

/**
 * Paint the world seen from above, in the style of the Minecraft map item.
 *
 * <p>A pixel takes the map colour of the highest visible block of its column. Land is brighter when it is
 * higher than the column drawn to its north and darker when it is lower, which makes the relief visible.
 * Water gets darker with depth.</p>
 *
 * <p>The pixels of a column of the image must be painted from top to bottom,
 * because each one is compared with the previous one.</p>
 */
public class TopViewPainter
{
    private static final int CHUNK_SIZE = 16;
    private static final int NO_SURFACE = Integer.MIN_VALUE;
    private static final Color TRANSPARENT = Color.fromRGB(0);
    private static final Color WATER = Material.WATER.createBlockData().getMapColor();

    private static final int MAX_BRIGHTNESS = 255;
    private static final int BRIGHT = 255;
    private static final int NORMAL = 220;
    private static final int DARK = 180;
    private static final int SHALLOW_WATER_DEPTH = 4;
    private static final int DEEP_WATER_DEPTH = 10;

    private final MapArea m_area;
    private final int m_yMin;
    private final int m_yMax;
    private final BufferedImage m_image;
    private final int[] m_northHeights;

    /**
     * Create a painter with a black image that covers the whole area.
     *
     * @param _area the area and the scale of the map
     * @param _yMin the lowest height drawn, inside the limits of the world
     * @param _yMax the highest height drawn, inside the limits of the world
     */
    public TopViewPainter(MapArea _area, int _yMin, int _yMax)
    {
        this.m_area = _area;
        this.m_yMin = _yMin;
        this.m_yMax = _yMax;
        this.m_image = new BufferedImage(_area.getWidth(), _area.getHeight(), BufferedImage.TYPE_INT_RGB);
        this.m_northHeights = new int[_area.getWidth()];
        Arrays.fill(m_northHeights, NO_SURFACE);
    }

    /**
     * Paint one pixel with the column of the world it stands for.
     * The pixel stays black if the column has no visible block between the two heights.
     *
     * @param _chunk  the content of the chunk that holds the column
     * @param _pixelX the pixel column
     * @param _pixelY the pixel row
     */
    public void paintPixel(ChunkSnapshot _chunk, int _pixelX, int _pixelY)
    {
        int blockZ = m_area.toBlockZ(_pixelY);
        if (_pixelY > 0 && m_area.toBlockZ(_pixelY - 1) == blockZ)
        {
            m_image.setRGB(_pixelX, _pixelY, m_image.getRGB(_pixelX, _pixelY - 1));
            return;
        }

        int x = Math.floorMod(m_area.toBlockX(_pixelX), CHUNK_SIZE);
        int z = Math.floorMod(blockZ, CHUNK_SIZE);
        int height = findSurface(_chunk, x, z);
        if (height != NO_SURFACE)
        {
            Color color = getBlockColor(_chunk, x, height, z);
            int brightness = WATER.equals(color)
                    ? getWaterBrightness(_chunk, x, height, z)
                    : getReliefBrightness(height, m_northHeights[_pixelX]);
            m_image.setRGB(_pixelX, _pixelY, shade(color, brightness));
        }
        m_northHeights[_pixelX] = height;
    }

    /**
     * Leave pixels unpainted, so that the ones below them are not compared with older ones.
     *
     * @param _fromX the first pixel column, included
     * @param _toX   the last pixel column, excluded
     */
    public void skipColumns(int _fromX, int _toX)
    {
        Arrays.fill(m_northHeights, _fromX, _toX, NO_SURFACE);
    }

    /**
     * Get the image painted so far.
     *
     * @return the map image
     */
    public BufferedImage getImage()
    {
        return m_image;
    }

    private int findSurface(ChunkSnapshot _chunk, int _x, int _z)
    {
        for (int y = m_yMax; y >= m_yMin; y--)
        {
            if (!TRANSPARENT.equals(getBlockColor(_chunk, _x, y, _z)))
            {
                return y;
            }
        }
        return NO_SURFACE;
    }

    private static Color getBlockColor(ChunkSnapshot _chunk, int _x, int _y, int _z)
    {
        if (_chunk.getBlockType(_x, _y, _z).isAir())
        {
            return TRANSPARENT;
        }
        return _chunk.getBlockData(_x, _y, _z).getMapColor();
    }

    private int getWaterBrightness(ChunkSnapshot _chunk, int _x, int _surface, int _z)
    {
        int lowest = Math.max(m_yMin, _surface - DEEP_WATER_DEPTH + 1);
        int depth = 0;
        for (int y = _surface; y >= lowest && WATER.equals(getBlockColor(_chunk, _x, y, _z)); y--)
        {
            depth++;
        }

        if (depth <= SHALLOW_WATER_DEPTH)
        {
            return BRIGHT;
        }
        return depth < DEEP_WATER_DEPTH ? NORMAL : DARK;
    }

    private static int getReliefBrightness(int _height, int _northHeight)
    {
        if (_northHeight == NO_SURFACE || _height == _northHeight)
        {
            return NORMAL;
        }
        return _height > _northHeight ? BRIGHT : DARK;
    }

    private static int shade(Color _color, int _brightness)
    {
        int red = _color.getRed() * _brightness / MAX_BRIGHTNESS;
        int green = _color.getGreen() * _brightness / MAX_BRIGHTNESS;
        int blue = _color.getBlue() * _brightness / MAX_BRIGHTNESS;
        return red << 16 | green << 8 | blue;
    }
}
