package fr.byxis.analytics.tool;

import org.bukkit.World;

/**
 * A named map of one world, for example its surface.
 * The names of the image files are built here, so that the maps of different worlds never share a file.
 */
public final class MapLayer
{
    private final World m_world;
    private final String m_name;

    /**
     * Create a layer.
     *
     * @param _world the world drawn on the map
     * @param _name  the name of the layer
     */
    public MapLayer(World _world, String _name)
    {
        this.m_world = _world;
        this.m_name = _name;
    }

    /**
     * Get the world drawn on the map.
     *
     * @return the world
     */
    public World getWorld()
    {
        return m_world;
    }

    /**
     * Get the layer that holds an enlarged copy of this one.
     *
     * @param _factor how many times wider and higher the copy is
     * @return the layer named &lt;layer&gt;_x&lt;factor&gt;
     */
    public MapLayer upscaled(int _factor)
    {
        return new MapLayer(m_world, m_name + "_x" + _factor);
    }

    /**
     * Get the name of the file that holds the scanned map.
     *
     * @return the file name, map_&lt;world&gt;_&lt;layer&gt;.png
     */
    public String getMapFileName()
    {
        return "map_" + m_world.getName() + "_" + m_name + ".png";
    }

    /**
     * Get the name of the file that holds a heatmap drawn over the map.
     *
     * @param _suffix what the heatmap shows
     * @return the file name, heatmap_&lt;world&gt;_&lt;layer&gt;_&lt;suffix&gt;.png
     */
    public String getHeatmapFileName(String _suffix)
    {
        return "heatmap_" + m_world.getName() + "_" + m_name + "_" + _suffix + ".png";
    }
}
