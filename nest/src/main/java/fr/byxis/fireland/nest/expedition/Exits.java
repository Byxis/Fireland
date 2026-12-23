package fr.byxis.fireland.nest.expedition;

import fr.byxis.fireland.nest.definition.Entrance;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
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
    private final InstantSource m_clock;
    private final Logger m_logger;
    private final Map<UUID, Instant> m_protectionEnds = new HashMap<>();

    /**
     * Create the service.
     *
     * @param _respawn gives the respawn point of a player
     * @param _clock   the current time
     * @param _logger  reports an entrance that does not work
     */
    public Exits(Function<Player, Location> _respawn, InstantSource _clock, Logger _logger)
    {
        this.m_respawn = _respawn;
        this.m_clock = _clock;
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
        World world = Bukkit.getWorld(_entrance.world());
        if (world == null)
        {
            m_logger.log(Level.WARNING, "The world {0} of an entrance does not exist", _entrance.world());
        }
        Location destination = world == null ? m_respawn.apply(_player) : _entrance.at().toLocation(world);
        if (!_player.teleport(destination))
        {
            m_logger.log(Level.WARNING, "{0} could not be brought out of a nest", _player.getName());
        }
        Instant now = m_clock.instant();
        m_protectionEnds.values().removeIf(end -> !end.isAfter(now));
        m_protectionEnds.put(_player.getUniqueId(), now.plus(PROTECTION));
    }

    /**
     * Tell if a player just left a nest, and can neither give nor receive damage.
     *
     * @param _player the player
     * @return whether the player is protected
     */
    public boolean isProtected(UUID _player)
    {
        Instant end = m_protectionEnds.get(_player);
        return end != null && end.isAfter(m_clock.instant());
    }
}
