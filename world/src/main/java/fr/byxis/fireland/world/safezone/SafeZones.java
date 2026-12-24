package fr.byxis.fireland.world.safezone;

import fr.byxis.fireland.common.protection.Protections;
import fr.byxis.fireland.core.event.EventPublisher;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * Who is in a safe zone, and what changes at the entrance and at the exit. The real position of the player always decides.
 * Call every method on the main thread.
 */
public class SafeZones
{
    /** How the name of the region of a safe zone starts. */
    public static final String PREFIX = "safe-zone_";

    private static final String ENTER_SOUND = "gun.hud.enter_safezone";
    private static final String LEAVE_SOUND = "gun.hud.leaving_safezone";

    private final Function<Location, Optional<String>> m_regions;
    private final Set<String> m_worlds;
    private final Duration m_protectionLength;
    private final Protections m_protections;
    private final AuctionAccess m_auctions;
    private final EventPublisher m_events;
    private final Map<UUID, String> m_visits = new HashMap<>();

    /**
     * Create the service, without any visitor.
     *
     * @param _regions          gives the safe zone of a location, if there is one
     * @param _worlds           the names of the worlds where leaving protects
     * @param _protectionLength how long this protection lasts
     * @param _protections      the protected players
     * @param _auctions         the right to sell, which exists only inside
     * @param _events           announces the entrances
     */
    public SafeZones(Function<Location, Optional<String>> _regions, Set<String> _worlds, Duration _protectionLength,
                     Protections _protections, AuctionAccess _auctions, EventPublisher _events)
    {
        this.m_regions = _regions;
        this.m_worlds = Set.copyOf(_worlds);
        this.m_protectionLength = _protectionLength;
        this.m_protections = _protections;
        this.m_auctions = _auctions;
        this.m_events = _events;
    }

    /**
     * Recognize the region of a safe zone.
     *
     * @param _region the name of a region
     * @return whether it is a safe zone
     */
    public static boolean isSafeZone(String _region)
    {
        return _region.startsWith(PREFIX);
    }

    /**
     * Tell if a player is in a safe zone.
     *
     * @param _player the player
     * @return whether they are inside now
     */
    public boolean contains(Player _player)
    {
        return m_regions.apply(_player.getLocation()).isPresent();
    }

    /**
     * Compare the position of a player with the last known one, and apply what changed. Nothing happens for a player who
     * did not cross a border, so it can be called at any time.
     *
     * @param _player the player
     */
    public void check(Player _player)
    {
        String zone = m_regions.apply(_player.getLocation()).orElse(null);
        String previous = m_visits.get(_player.getUniqueId());
        if (zone == null && previous != null)
        {
            leave(_player);
        }
        else if (zone != null && !zone.equals(previous))
        {
            m_visits.put(_player.getUniqueId(), zone);
            if (previous == null)
            {
                enter(_player);
            }
            m_events.publish(new SafeZoneEnteredEvent(_player, zone));
        }
    }

    private void enter(Player _player)
    {
        m_protections.end(_player);
        m_auctions.open(_player);
        if (!_player.getGameMode().isInvulnerable())
        {
            _player.playSound(_player.getLocation(), ENTER_SOUND, 1, 1);
        }
    }

    private void leave(Player _player)
    {
        forget(_player);
        if (!_player.getGameMode().isInvulnerable() && m_worlds.contains(_player.getWorld().getName()))
        {
            m_protections.start(_player, m_protectionLength);
            _player.playSound(_player.getLocation(), LEAVE_SOUND, 1, 1);
        }
    }

    /**
     * End the visit of a player who disconnects. It is not an exit, so it gives no protection.
     *
     * @param _player the player
     */
    public void forget(Player _player)
    {
        m_visits.remove(_player.getUniqueId());
        m_auctions.close(_player);
    }
}
