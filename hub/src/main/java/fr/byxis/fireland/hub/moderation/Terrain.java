package fr.byxis.fireland.hub.moderation;

import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * What the blocks around a player look like.
 */
public interface Terrain
{
    /**
     * Find where a falling player lands.
     *
     * @param _from where they are
     * @return the ground or the surface of the water, or empty above the void or above lava
     */
    Optional<Location> findGround(Location _from);

    /**
     * Tell if a block is in the way of a player.
     *
     * @param _player the player
     * @param _place  where they would stand
     * @return whether they would be inside a block
     */
    boolean isBlocked(Player _player, Location _place);
}
