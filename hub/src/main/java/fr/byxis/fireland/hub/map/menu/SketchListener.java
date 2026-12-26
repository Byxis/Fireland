package fr.byxis.fireland.hub.map.menu;

import fr.byxis.fireland.hub.map.border.ZoneBorders;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Reads the clicks of the tool that chooses the corners of a zone.
 */
class SketchListener implements Listener
{
    private final ZoneSketches m_sketches;
    private final ZoneBorders m_borders;

    /**
     * Create the listener.
     *
     * @param _sketches the corners
     * @param _borders  the borders that each builder sees
     */
    SketchListener(ZoneSketches _sketches, ZoneBorders _borders)
    {
        this.m_sketches = _sketches;
        this.m_borders = _borders;
    }

    /**
     * Choose a corner. The tool does nothing else, so it neither breaks a block nor opens a door.
     *
     * @param _event the click
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(PlayerInteractEvent _event)
    {
        if (_event.getAction() != Action.PHYSICAL && m_sketches.isTool(_event.getItem()))
        {
            _event.setCancelled(true);
            if (_event.getHand() == EquipmentSlot.HAND)
            {
                m_sketches.click(_event.getPlayer());
            }
        }
    }

    /**
     * Forget a player who leaves.
     *
     * @param _event the player
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent _event)
    {
        m_sketches.stop(_event.getPlayer());
        m_borders.forget(_event.getPlayer());
    }
}
