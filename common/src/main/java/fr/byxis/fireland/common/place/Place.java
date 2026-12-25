package fr.byxis.fireland.common.place;

import fr.byxis.fireland.common.config.FileSection;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.Location;

/**
 * A place written in a file. Its world may not be loaded yet.
 *
 * @param world the name of the world
 * @param x     the position from west to east
 * @param y     the height
 * @param z     the position from north to south
 * @param yaw   the direction of the look, in degrees from the south
 * @param pitch the height of the look, in degrees from the horizon, positive for the ground
 */
public record Place(String world, double x, double y, double z, float yaw, float pitch)
{
    private static final double FARTHEST = 30_000_000;
    private static final double HALF_TURN = 180;
    private static final double STRAIGHT_DOWN = 90;

    /**
     * Remember a place of the game.
     *
     * @param _location the location, in a loaded world
     * @return the place
     */
    public static Place of(Location _location)
    {
        return new Place(_location.getWorld().getName(), _location.getX(), _location.getY(), _location.getZ(),
                _location.getYaw(), _location.getPitch());
    }

    /**
     * Read a place.
     *
     * @param _section its values
     * @return the place
     * @throws IllegalStateException if a value is wrong
     */
    public static Place read(FileSection _section)
    {
        _section.allowOnly("world", "x", "y", "z", "yaw", "pitch");
        return new Place(_section.requiredText("world"), _section.decimal("x", -FARTHEST, FARTHEST),
                _section.decimal("y", -FARTHEST, FARTHEST), _section.decimal("z", -FARTHEST, FARTHEST),
                readAngle(_section, "yaw", HALF_TURN), readAngle(_section, "pitch", STRAIGHT_DOWN));
    }

    private static float readAngle(FileSection _section, String _key, double _limit)
    {
        return _section.keys().contains(_key) ? (float) _section.decimal(_key, -_limit, _limit) : 0;
    }

    /**
     * Find the place in the game.
     *
     * @return the location, or empty if the world is not loaded
     */
    public Optional<Location> find()
    {
        return Optional.ofNullable(Bukkit.getWorld(world)).map(loaded -> new Location(loaded, x, y, z, yaw, pitch));
    }
}
