package fr.byxis.fireland.survival.thirst;

import com.destroystokyo.paper.event.player.PlayerPickupExperienceEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockExpEvent;
import org.bukkit.event.entity.EntityDeathEvent;

/**
 * Turn the experience of the game off, because its bar shows the thirst. The levels of Fireland are not concerned.
 */
public class VanillaExperienceListener implements Listener
{
    /**
     * Make a death drop no experience.
     *
     * @param _event the death of a creature or of a player
     */
    @EventHandler
    public void onDeath(EntityDeathEvent _event)
    {
        _event.setDroppedExp(0);
    }

    /**
     * Make a mined block or an emptied furnace give no experience.
     *
     * @param _event the experience of the block
     */
    @EventHandler
    public void onBlock(BlockExpEvent _event)
    {
        _event.setExpToDrop(0);
    }

    /**
     * Remove an orb that comes from anywhere else, as soon as a player touches it.
     *
     * @param _event the pickup
     */
    @EventHandler
    public void onPickup(PlayerPickupExperienceEvent _event)
    {
        _event.setCancelled(true);
        _event.getExperienceOrb().remove();
    }
}
