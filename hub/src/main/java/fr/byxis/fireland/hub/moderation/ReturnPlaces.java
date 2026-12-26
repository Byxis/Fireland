package fr.byxis.fireland.hub.moderation;

import fr.byxis.fireland.common.place.Place;
import java.util.Optional;
import java.util.function.Function;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * Chooses where a player comes back to, so nobody falls, suffocates or gets stuck because of the staff mode, the build mode or an
 * update of the map.
 */
public class ReturnPlaces
{
    /** How far below the feet a block still carries a player. */
    private static final double SUPPORT_DEPTH = 0.05;

    private final Terrain m_terrain;
    private final Function<Player, Location> m_respawn;

    /**
     * Create the choice.
     *
     * @param _terrain the blocks of the worlds
     * @param _respawn gives the respawn point of a player
     */
    public ReturnPlaces(Terrain _terrain, Function<Player, Location> _respawn)
    {
        this.m_terrain = _terrain;
        this.m_respawn = _respawn;
    }

    /**
     * Choose the place to keep for a moderator who enters the mode.
     *
     * @param _player the moderator
     * @return where they are, or the ground below if they fall, or their respawn point if there is none
     */
    public Location choose(Player _player)
    {
        Location current = _player.getLocation();
        if (_player.isFlying() || _player.isInWater() || _player.isClimbing() || isStanding(_player, current))
        {
            return current;
        }
        return m_terrain.findGround(current).orElseGet(() -> respawnOf(_player));
    }

    /**
     * Tell if a block carries a player. On an edge, this block is not under their middle, so {@link Terrain#findGround} misses it.
     *
     * @param _player the player
     * @param _place  where they are
     * @return whether they stand on something
     */
    private boolean isStanding(Player _player, Location _place)
    {
        return !m_terrain.isBlocked(_player, _place)
                && m_terrain.isBlocked(_player, _place.clone().subtract(0, SUPPORT_DEPTH, 0));
    }

    /**
     * Find a kept place again. If blocks were built there, it is the first free place above them.
     *
     * @param _player the moderator
     * @param _point  what was kept
     * @return the place, or empty if its world does not exist any more or if there is no free place
     */
    public Optional<Location> find(Player _player, ReturnPoint _point)
    {
        Optional<Location> kept = _point.place().flatMap(Place::find);
        return _point.mode() == GameMode.SPECTATOR ? kept : kept.flatMap(place -> findFree(_player, place));
    }

    /**
     * Find the first place above a point where a player is not in a block.
     *
     * @param _player the player
     * @param _place  the point
     * @return the point itself if it is free, or empty if there is no place up to the top of the world
     */
    public Optional<Location> findFree(Player _player, Location _place)
    {
        Location place = _place.clone();
        while (m_terrain.isBlocked(_player, place))
        {
            place.setY(place.getBlockY() + 1);
            if (place.getY() >= place.getWorld().getMaxHeight())
            {
                return Optional.empty();
            }
        }
        return Optional.of(place);
    }

    /**
     * Get the place of a player who has no other one.
     *
     * @param _player the player
     * @return their respawn point
     */
    public Location respawnOf(Player _player)
    {
        return m_respawn.apply(_player);
    }
}
