package fr.byxis.fireland.nest.expedition;

import fr.byxis.fireland.common.protection.Protections;
import fr.byxis.fireland.nest.definition.Entrance;
import java.time.Duration;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Brings the players back in front of their nest, where nobody can hurt them at once.
 */
public class Exits
{
    private static final Duration PROTECTION = Duration.ofSeconds(5);

    private final Function<Player, Location> m_respawn;
    private final Protections m_protections;
    private final Logger m_logger;

    /**
     * Create the service.
     *
     * @param _respawn     gives the respawn point of a player
     * @param _protections the players that nothing can hurt
     * @param _logger      reports an entrance that does not work
     */
    public Exits(Function<Player, Location> _respawn, Protections _protections, Logger _logger)
    {
        this.m_respawn = _respawn;
        this.m_protections = _protections;
        this.m_logger = _logger;
    }

    /**
     * Bring a player back in front of a nest. If its world does not exist, the player goes to their respawn point, so nobody is
     * ever locked inside.
     *
     * @param _player   the player
     * @param _entrance the place in front of the nest
     */
    public void leave(Player _player, Entrance _entrance)
    {
        if (!_player.teleport(destinationOf(_player, _entrance)))
        {
            m_logger.log(Level.WARNING, "{0} could not be brought out of a nest", _player.getName());
        }
        m_protections.start(_player, PROTECTION);
    }

    /**
     * Find where a player goes when they leave a nest.
     *
     * @param _player   the player
     * @param _entrance the place in front of the nest
     * @return this place, or the respawn point of the player if its world does not exist
     */
    public Location destinationOf(Player _player, Entrance _entrance)
    {
        World world = Bukkit.getWorld(_entrance.world());
        if (world == null)
        {
            m_logger.log(Level.WARNING, "The world {0} of an entrance does not exist", _entrance.world());
        }
        return world == null ? m_respawn.apply(_player) : _entrance.at().toLocation(world);
    }
}
