package fr.byxis.fireland.analytics.map;

import java.util.Optional;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The part of the world drawn on the maps, and the scale it is drawn at.
 * The map scan and the heatmaps both convert their coordinates here, which keeps them aligned.
 *
 * <p>The scale is the number of blocks per pixel divided by the zoom. Below one block per pixel,
 * a block is drawn on several pixels.</p>
 */
public final class MapArea
{
    /**
     * The largest width or height of a map image, in pixels. Larger images need too much memory for the server.
     */
    public static final int MAX_IMAGE_SIDE = 10_000;

    private final int m_minX;
    private final int m_minZ;
    private final int m_columns;
    private final int m_rows;
    private final int m_blocksPerPixel;
    private final int m_zoom;

    /**
     * Create an area without zoom. The right and bottom edges are moved outwards to fill the last pixels.
     *
     * @param _minX           the X coordinate of the left edge, included
     * @param _maxX           the X coordinate of the right edge, excluded
     * @param _minZ           the Z coordinate of the top edge, included
     * @param _maxZ           the Z coordinate of the bottom edge, excluded
     * @param _blocksPerPixel the width in blocks of the square drawn by one pixel
     * @throws IllegalArgumentException if a minimum is not below its maximum or the scale is below 1
     */
    public MapArea(int _minX, int _maxX, int _minZ, int _maxZ, int _blocksPerPixel)
    {
        if (_minX >= _maxX || _minZ >= _maxZ)
        {
            throw new IllegalArgumentException("min-x and min-z must be lower than max-x and max-z");
        }
        if (_blocksPerPixel < 1)
        {
            throw new IllegalArgumentException("blocks-per-pixel must be at least 1");
        }
        this.m_minX = _minX;
        this.m_minZ = _minZ;
        this.m_columns = Math.ceilDiv(_maxX - _minX, _blocksPerPixel);
        this.m_rows = Math.ceilDiv(_maxZ - _minZ, _blocksPerPixel);
        this.m_blocksPerPixel = _blocksPerPixel;
        this.m_zoom = 1;
    }

    private MapArea(MapArea _area, int _zoom)
    {
        this.m_minX = _area.m_minX;
        this.m_minZ = _area.m_minZ;
        this.m_columns = _area.m_columns;
        this.m_rows = _area.m_rows;
        this.m_blocksPerPixel = _area.m_blocksPerPixel;
        this.m_zoom = _zoom;
    }

    /**
     * Read the area from its settings.
     *
     * @param _settings the analytics.map section of the configuration
     * @return the area
     * @throws IllegalArgumentException if a minimum is not below its maximum or the scale is below 1
     */
    public static MapArea from(ConfigurationSection _settings)
    {
        return new MapArea(
                _settings.getInt("min-x"),
                _settings.getInt("max-x"),
                _settings.getInt("min-z"),
                _settings.getInt("max-z"),
                _settings.getInt("blocks-per-pixel"));
    }

    /**
     * Get the same area drawn on a larger image.
     *
     * @param _zoom how many times wider and higher the image is than the one without zoom, at least 1
     * @return the zoomed area
     */
    public MapArea withZoom(int _zoom)
    {
        return new MapArea(this, _zoom);
    }

    /**
     * Find the zoom an existing image of this area was drawn with.
     *
     * @param _width  the width of the image in pixels
     * @param _height the height of the image in pixels
     * @return the area at the zoom of the image, or empty if the image cannot show this area
     */
    public Optional<MapArea> matchImage(int _width, int _height)
    {
        int zoom = _width / m_columns;
        if (zoom < 1 || m_columns * zoom != _width || m_rows * zoom != _height)
        {
            return Optional.empty();
        }
        return Optional.of(withZoom(zoom));
    }

    /**
     * Get the lowest X coordinate of the area.
     *
     * @return the X coordinate of the left edge, included
     */
    public int getMinX()
    {
        return m_minX;
    }

    /**
     * Get the highest X coordinate of the area.
     *
     * @return the X coordinate of the right edge, excluded
     */
    public int getMaxX()
    {
        return m_minX + m_columns * m_blocksPerPixel;
    }

    /**
     * Get the lowest Z coordinate of the area.
     *
     * @return the Z coordinate of the top edge, included
     */
    public int getMinZ()
    {
        return m_minZ;
    }

    /**
     * Get the highest Z coordinate of the area.
     *
     * @return the Z coordinate of the bottom edge, excluded
     */
    public int getMaxZ()
    {
        return m_minZ + m_rows * m_blocksPerPixel;
    }

    /**
     * Get the width of the map image.
     *
     * @return the width in pixels
     */
    public int getWidth()
    {
        return m_columns * m_zoom;
    }

    /**
     * Get the height of the map image.
     *
     * @return the height in pixels
     */
    public int getHeight()
    {
        return m_rows * m_zoom;
    }

    /**
     * Convert a distance in the world into a distance on the image.
     *
     * @param _blocks the distance in blocks
     * @return the distance in pixels
     */
    public float toPixels(float _blocks)
    {
        return _blocks * m_zoom / m_blocksPerPixel;
    }

    /**
     * Convert an X coordinate of the world into a pixel column.
     *
     * @param _blockX the X coordinate in the world
     * @return the pixel column, outside the image if the coordinate is outside the area
     */
    public int toPixelX(int _blockX)
    {
        return Math.floorDiv((_blockX - m_minX) * m_zoom, m_blocksPerPixel);
    }

    /**
     * Convert a Z coordinate of the world into a pixel row.
     *
     * @param _blockZ the Z coordinate in the world
     * @return the pixel row, outside the image if the coordinate is outside the area
     */
    public int toPixelY(int _blockZ)
    {
        return Math.floorDiv((_blockZ - m_minZ) * m_zoom, m_blocksPerPixel);
    }

    /**
     * Get the X coordinate of the block drawn by a pixel column.
     *
     * @param _pixelX the pixel column
     * @return the X coordinate in the world
     */
    public int toBlockX(int _pixelX)
    {
        return m_minX + _pixelX * m_blocksPerPixel / m_zoom;
    }

    /**
     * Get the Z coordinate of the block drawn by a pixel row.
     *
     * @param _pixelY the pixel row
     * @return the Z coordinate in the world
     */
    public int toBlockZ(int _pixelY)
    {
        return m_minZ + _pixelY * m_blocksPerPixel / m_zoom;
    }

    /**
     * Find the first pixel column that draws a block at or after an X coordinate.
     *
     * @param _blockX the X coordinate in the world
     * @return the pixel column, from 0 to the width of the image
     */
    public int firstPixelX(int _blockX)
    {
        return Math.clamp(Math.ceilDiv((_blockX - m_minX) * m_zoom, m_blocksPerPixel), 0, getWidth());
    }

    /**
     * Find the first pixel row that draws a block at or after a Z coordinate.
     *
     * @param _blockZ the Z coordinate in the world
     * @return the pixel row, from 0 to the height of the image
     */
    public int firstPixelY(int _blockZ)
    {
        return Math.clamp(Math.ceilDiv((_blockZ - m_minZ) * m_zoom, m_blocksPerPixel), 0, getHeight());
    }
}
