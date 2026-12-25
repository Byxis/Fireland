package fr.byxis.fireland.common.place;

import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.Location;

/**
 * A block of a world that may not be loaded.
 *
 * @param world the name of the world
 * @param x     the position to the east
 * @param y     the height
 * @param z     the position to the south
 */
public record BlockPlace(String world, int x, int y, int z)
{
    private static final double CENTER = 0.5;

    /**
     * Get the block of a position.
     *
     * @param _location the position
     * @return the block
     */
    public static BlockPlace of(Location _location)
    {
        return new BlockPlace(_location.getWorld().getName(), _location.getBlockX(), _location.getBlockY(),
                _location.getBlockZ());
    }

    /**
     * Get the position where a player stands on this block.
     *
     * @return the position, or empty if the world is not loaded
     */
    public Optional<Location> location()
    {
        return Optional.ofNullable(Bukkit.getWorld(world))
                .map(found -> new Location(found, x + CENTER, y, z + CENTER));
    }
}
