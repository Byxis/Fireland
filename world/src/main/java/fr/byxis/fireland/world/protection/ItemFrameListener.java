package fr.byxis.fireland.world.protection;

import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Keep the item frames and what they show, whatever hits them. Only a player in creative mode can break one by hand.
 */
public class ItemFrameListener implements Listener
{
    private final Protection m_protection;

    /**
     * Create the listener.
     *
     * @param _protection what is protected
     */
    public ItemFrameListener(Protection _protection)
    {
        this.m_protection = _protection;
    }

    /**
     * Keep the frame.
     *
     * @param _event the frame that breaks
     */
    @EventHandler(ignoreCancelled = true)
    public void onBreak(HangingBreakEvent _event)
    {
        protect(_event, _event.getEntity(),
                _event instanceof HangingBreakByEntityEvent byEntity ? byEntity.getRemover() : null);
    }

    /**
     * Keep the item in the frame.
     *
     * @param _event the hit, which would drop the item
     */
    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent _event)
    {
        protect(_event, _event.getEntity(),
                _event instanceof EntityDamageByEntityEvent byEntity ? byEntity.getDamager() : null);
    }

    private void protect(Cancellable _event, Entity _target, @Nullable Entity _cause)
    {
        boolean isStaff = _cause instanceof Player player && !m_protection.appliesTo(player);
        if (_target instanceof ItemFrame && m_protection.isActiveIn(_target.getWorld()) && !isStaff)
        {
            _event.setCancelled(true);
        }
    }
}
