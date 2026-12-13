package fr.byxis.fireland.analytics.map;

import java.util.regex.Pattern;

/**
 * A named map of one world, for example its surface.
 * The names of the image files are built here, so the maps of different worlds never share a file.
 *
 * @param world the name of the world
 * @param name  the name of the layer, without any character that could lead to another folder
 */
public record MapLayer(String world, String name)
{
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]+");

    /**
     * Check the layer.
     *
     * @throws IllegalArgumentException if the name is not valid
     */
    public MapLayer
    {
        if (!isValidName(name))
        {
            throw new IllegalArgumentException("Invalid layer name: " + name);
        }
    }

    /**
     * Tell whether a name can be used for a layer.
     *
     * @param _name the name
     * @return true if it only has letters, digits, hyphens and underscores
     */
    public static boolean isValidName(String _name)
    {
        return NAME.matcher(_name).matches();
    }

    /**
     * Get the layer that holds an enlarged copy of this one.
     *
     * @param _factor how many times wider and higher the copy is
     * @return the layer named &lt;layer&gt;_x&lt;factor&gt;
     */
    public MapLayer upscaled(int _factor)
    {
        return new MapLayer(world, name + "_x" + _factor);
    }

    /**
     * Get the name of the file that holds the scanned map.
     *
     * @return the file name, map_&lt;world&gt;_&lt;layer&gt;.png
     */
    public String mapFileName()
    {
        return "map_" + world + "_" + name + ".png";
    }

    /**
     * Get the name of the file that holds a heatmap drawn over the map.
     *
     * @param _suffix what the heatmap shows
     * @return the file name, heatmap_&lt;world&gt;_&lt;layer&gt;_&lt;suffix&gt;.png
     */
    public String heatmapFileName(String _suffix)
    {
        return "heatmap_" + world + "_" + name + "_" + _suffix + ".png";
    }
}
