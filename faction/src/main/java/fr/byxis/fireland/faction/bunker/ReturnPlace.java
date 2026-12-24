package fr.byxis.fireland.faction.bunker;

import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.Location;

/**
 * Where a player goes when they leave a bunker.
 *
 * @param world the name of the world
 * @param x     the first coordinate
 * @param y     the height
 * @param z     the last coordinate
 * @param yaw   where the player looks, on the sides
 * @param pitch where the player looks, up or down
 */
public record ReturnPlace(String world, double x, double y, double z, float yaw, float pitch)
{
    /**
     * Remember a place.
     *
     * @param _location the place
     * @return the place, which can be saved
     */
    public static ReturnPlace of(Location _location)
    {
        return new ReturnPlace(_location.getWorld().getName(), _location.getX(), _location.getY(), _location.getZ(),
                _location.getYaw(), _location.getPitch());
    }

    /**
     * Find the place in the game.
     *
     * @return the place, or empty if its world does not exist any more
     */
    public Optional<Location> find()
    {
        return Optional.ofNullable(Bukkit.getWorld(world))
                .map(found -> new Location(found, x, y, z, yaw, pitch));
    }
}
