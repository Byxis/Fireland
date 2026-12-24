package fr.byxis.fireland.hub.building;

import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Refuses what the staff builds by hand on the closed map. Only the creative mode is concerned: what a player can do in the
 * game does not change.
 */
public class MapLockListener implements Listener
{
    private final MapLock m_lock;

    /**
     * Create the listener.
     *
     * @param _lock tells if the map is closed
     */
    public MapLockListener(MapLock _lock)
    {
        this.m_lock = _lock;
    }

    /**
     * Remind the reviewers of a maintenance.
     *
     * @param _event the player who connects
     */
    @EventHandler
    public void onJoin(PlayerJoinEvent _event)
    {
        m_lock.join(_event.getPlayer());
    }

    /**
     * Refuse a block.
     *
     * @param _event the block
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent _event)
    {
        refuse(_event.getPlayer(), _event);
    }

    /**
     * Keep a block.
     *
     * @param _event the block
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent _event)
    {
        refuse(_event.getPlayer(), _event);
    }

    /**
     * Refuse water or lava.
     *
     * @param _event the bucket
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent _event)
    {
        refuse(_event.getPlayer(), _event);
    }

    /**
     * Keep the water or the lava.
     *
     * @param _event the bucket
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent _event)
    {
        refuse(_event.getPlayer(), _event);
    }

    /**
     * Refuse a frame or a painting.
     *
     * @param _event the frame
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHang(HangingPlaceEvent _event)
    {
        refuse(_event.getPlayer(), _event);
    }

    /**
     * Keep a frame or a painting.
     *
     * @param _event the frame
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onUnhang(HangingBreakByEntityEvent _event)
    {
        refuse(_event.getRemover() instanceof Player player ? player : null, _event);
    }

    private void refuse(@Nullable Player _player, Cancellable _event)
    {
        if (_player != null && _player.getGameMode() == GameMode.CREATIVE && m_lock.isClosed(_player.getWorld()))
        {
            _event.setCancelled(true);
            m_lock.explain(_player);
        }
    }
}
