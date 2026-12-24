package fr.byxis.fireland.world.safezone;

import de.netzkronehd.wgregionevents.events.RegionEnteredEvent;
import de.netzkronehd.wgregionevents.events.RegionLeftEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Check the players who cross the border of a region. WGRegionEvents announces it one tick after the move, so the position
 * is the new one, but the player can already be gone.
 */
public class RegionListener implements Listener
{
    private final SafeZones m_zones;

    /**
     * Create the listener.
     *
     * @param _zones the safe zones
     */
    public RegionListener(SafeZones _zones)
    {
        this.m_zones = _zones;
    }

    /**
     * Check a player who entered a region.
     *
     * @param _event the entrance
     */
    @EventHandler
    public void onEntered(RegionEnteredEvent _event)
    {
        check(_event.getPlayer(), _event.getRegion().getId());
    }

    /**
     * Check a player who left a region.
     *
     * @param _event the exit, also announced when the player disconnects
     */
    @EventHandler
    public void onLeft(RegionLeftEvent _event)
    {
        check(_event.getPlayer(), _event.getRegion().getId());
    }

    private void check(Player _player, String _region)
    {
        if (_player.isOnline() && SafeZones.isSafeZone(_region))
        {
            m_zones.check(_player);
        }
    }
}
