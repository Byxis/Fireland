package fr.byxis.fireland.world.protection;

import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.entity.EntityType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.entity.EntitySpawnEvent;

/**
 * Keep the map as it was built: some creatures never appear, the vines do not spread and the corals do not die.
 */
public class NatureListener implements Listener
{
    private final Protection m_protection;

    /**
     * Create the listener.
     *
     * @param _protection what is protected
     */
    public NatureListener(Protection _protection)
    {
        this.m_protection = _protection;
    }

    /**
     * Refuse a blocked creature, and silence the silverfish.
     *
     * @param _event the creature that appears
     */
    @EventHandler(ignoreCancelled = true)
    public void onSpawn(EntitySpawnEvent _event)
    {
        if (!m_protection.isActiveIn(_event.getEntity().getWorld()))
        {
            return;
        }
        if (m_protection.creatures().contains(_event.getEntityType()))
        {
            _event.setCancelled(true);
        }
        else if (_event.getEntityType() == EntityType.SILVERFISH)
        {
            _event.getEntity().setSilent(true);
        }
    }

    /**
     * Stop the vines.
     *
     * @param _event the block that spreads
     */
    @EventHandler(ignoreCancelled = true)
    public void onSpread(BlockSpreadEvent _event)
    {
        if (_event.getNewState().getType() == Material.VINE && m_protection.isActiveIn(_event.getBlock().getWorld()))
        {
            _event.setCancelled(true);
        }
    }

    /**
     * Keep the corals alive out of the water.
     *
     * @param _event the block that fades
     */
    @EventHandler(ignoreCancelled = true)
    public void onFade(BlockFadeEvent _event)
    {
        if (isCoral(_event.getBlock().getType()) && m_protection.isActiveIn(_event.getBlock().getWorld()))
        {
            _event.setCancelled(true);
        }
    }

    private static boolean isCoral(Material _block)
    {
        return Tag.CORALS.isTagged(_block) || Tag.WALL_CORALS.isTagged(_block) || Tag.CORAL_BLOCKS.isTagged(_block);
    }
}
