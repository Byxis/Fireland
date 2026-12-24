package fr.byxis.fireland.world.protection;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;

/**
 * Refuse what a player cannot do with the blocks of the map: open the ones of Minecraft, craft, and keep an iron door.
 */
public class PlayerActionListener implements Listener
{
    private final Protection m_protection;

    /**
     * Create the listener.
     *
     * @param _protection what is protected
     */
    public PlayerActionListener(Protection _protection)
    {
        this.m_protection = _protection;
    }

    /**
     * Keep a blocked block closed. This comes after the other listeners, which can give another use to the block.
     *
     * @param _event the click
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(PlayerInteractEvent _event)
    {
        if (_event.getAction() == Action.RIGHT_CLICK_BLOCK && _event.getClickedBlock() != null
                && m_protection.blocks().contains(_event.getClickedBlock().getType())
                && m_protection.appliesTo(_event.getPlayer()))
        {
            _event.setCancelled(true);
        }
    }

    /**
     * Refuse a craft of Minecraft.
     *
     * @param _event the craft
     */
    @EventHandler(ignoreCancelled = true)
    public void onCraft(CraftItemEvent _event)
    {
        if (_event.getWhoClicked() instanceof Player player && m_protection.appliesTo(player))
        {
            _event.setCancelled(true);
        }
    }

    /**
     * Make an iron door disappear instead of giving it to a player, because it comes from a broken door of the map.
     *
     * @param _event the item on the ground
     */
    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent _event)
    {
        if (_event.getItem().getItemStack().getType() == Material.IRON_DOOR
                && _event.getEntity() instanceof Player player && m_protection.appliesTo(player))
        {
            _event.setCancelled(true);
            _event.getItem().remove();
        }
    }
}
