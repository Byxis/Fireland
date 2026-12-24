package fr.byxis.fireland.world.respawn;

import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.world.SafeZoneSettings;
import fr.byxis.fireland.world.safezone.SafeZoneEnteredEvent;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import java.util.logging.Logger;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

/**
 * Send the players to their place: the new ones to the tutorial, and the dead ones to their respawn point.
 */
public class RespawnListener implements Listener
{
    private static final String DEATH_SOUND = "minecraft:gun.hud.death";
    private static final float DEATH_VOLUME = 10;

    private final SafeZoneSettings m_settings;
    private final SessionStore<Journey> m_journeys;
    private final RespawnPoints m_points;
    private final Consumer<Player> m_welcomeGift;
    private final Logger m_logger;
    private final Set<String> m_unknownZones = new HashSet<>();

    /**
     * Create the listener.
     *
     * @param _settings    the places
     * @param _journeys    the journeys of the connected players
     * @param _points      the respawn points
     * @param _welcomeGift gives a new player what they need at the start
     * @param _logger      reports the safe zones without an arrival
     */
    public RespawnListener(SafeZoneSettings _settings, SessionStore<Journey> _journeys, RespawnPoints _points,
                           Consumer<Player> _welcomeGift, Logger _logger)
    {
        this.m_settings = _settings;
        this.m_journeys = _journeys;
        this.m_points = _points;
        this.m_welcomeGift = _welcomeGift;
        this.m_logger = _logger;
    }

    /**
     * Welcome a player who joins for the first time. If the world of the arrival is not loaded, the next join tries again.
     *
     * @param _event the player who joins
     */
    @EventHandler
    public void onJoin(PlayerJoinEvent _event)
    {
        Player player = _event.getPlayer();
        boolean isNew = m_journeys.find(player.getUniqueId()).filter(journey -> !journey.isWelcomed()).isPresent();
        Location arrival = m_settings.firstJoin().find().orElse(null);
        if (isNew && arrival != null && player.teleport(arrival))
        {
            m_journeys.update(player.getUniqueId(), Journey::welcome);
            m_welcomeGift.accept(player);
        }
    }

    /**
     * Remember the last safe zone of a player.
     *
     * @param _event the entrance
     */
    @EventHandler
    public void onSafeZone(SafeZoneEnteredEvent _event)
    {
        String zone = _event.getZone();
        if (m_settings.arrivals().containsKey(zone))
        {
            m_journeys.update(_event.getPlayer().getUniqueId(), journey -> journey.visit(zone));
        }
        else if (m_unknownZones.add(zone))
        {
            m_logger.warning(SafeZoneSettings.FILE + ": " + zone + " has no arrival, so nobody comes back to life there");
        }
    }

    /**
     * Play the sound of the death to the player.
     *
     * @param _event the death
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent _event)
    {
        Player player = _event.getEntity();
        player.playSound(player.getLocation(), DEATH_SOUND, DEATH_VOLUME, 1);
    }

    /**
     * Choose where a dead player comes back to life. WGRegionEvents reads the place just after, so it must be known by then.
     *
     * @param _event the respawn
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onRespawn(PlayerRespawnEvent _event)
    {
        _event.setRespawnLocation(m_points.of(_event.getPlayer()));
    }
}
