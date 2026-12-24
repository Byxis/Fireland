package fr.byxis.fireland.world.safezone;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Check the position of the players who join or come back to life, and forget the ones who leave.
 */
public class SafeZoneListener implements Listener
{
    private final SafeZones m_zones;

    /**
     * Create the listener.
     *
     * @param _zones the safe zones
     */
    public SafeZoneListener(SafeZones _zones)
    {
        this.m_zones = _zones;
    }

    /**
     * Check a player who joins, once every other listener had the time to teleport them.
     *
     * @param _event the player who joins
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent _event)
    {
        m_zones.check(_event.getPlayer());
    }

    /**
     * Check a player who came back to life.
     *
     * @param _event the player, already at the respawn point
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerPostRespawnEvent _event)
    {
        m_zones.check(_event.getPlayer());
    }

    /**
     * Forget a player who leaves the server.
     *
     * @param _event the player who leaves
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent _event)
    {
        m_zones.forget(_event.getPlayer());
    }
}
