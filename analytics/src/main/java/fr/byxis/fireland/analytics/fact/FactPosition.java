package fr.byxis.fireland.analytics.fact;

import org.bukkit.Location;

/**
 * The block where a fact happened.
 *
 * @param world the name of the world
 * @param x     the X coordinate
 * @param y     the height
 * @param z     the Z coordinate
 */
public record FactPosition(String world, int x, int y, int z)
{
    /**
     * Get the block that contains a location.
     *
     * @param _location the location, in a loaded world
     * @return its block
     */
    public static FactPosition of(Location _location)
    {
        return new FactPosition(_location.getWorld().getName(),
                _location.getBlockX(), _location.getBlockY(), _location.getBlockZ());
    }
}
