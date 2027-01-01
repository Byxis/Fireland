package fr.byxis.fireland.world.envoy;

import fr.byxis.fireland.common.place.BlockPlace;
import fr.byxis.fireland.core.session.PlayerDataSaveEvent;
import java.util.List;
import java.util.Set;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Opens the drop, lets players take from it but never put in it, protects its block and saves it with the world.
 */
public class EnvoyListener implements Listener
{
    private static final Set<InventoryAction> TAKING = Set.of(InventoryAction.PICKUP_ALL, InventoryAction.PICKUP_HALF,
            InventoryAction.PICKUP_SOME, InventoryAction.PICKUP_ONE, InventoryAction.MOVE_TO_OTHER_INVENTORY,
            InventoryAction.COLLECT_TO_CURSOR, InventoryAction.DROP_ALL_SLOT, InventoryAction.DROP_ONE_SLOT,
            InventoryAction.DROP_ALL_CURSOR, InventoryAction.DROP_ONE_CURSOR, InventoryAction.NOTHING);

    private final Envoys m_envoys;

    /**
     * Create the listener.
     *
     * @param _envoys the drop
     */
    public EnvoyListener(Envoys _envoys)
    {
        this.m_envoys = _envoys;
    }

    /**
     * Open the drop on a right click on its block.
     *
     * @param _event the click
     */
    @EventHandler
    public void onClick(PlayerInteractEvent _event)
    {
        Block block = _event.getClickedBlock();
        if (_event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null || !isCrate(block))
        {
            return;
        }
        _event.setUseInteractedBlock(Event.Result.DENY);
        _event.setUseItemInHand(Event.Result.DENY);
        if (_event.getHand() == EquipmentSlot.HAND)
        {
            m_envoys.open(_event.getPlayer());
        }
    }

    /**
     * Refuse every click that would put something in the drop.
     *
     * @param _event the click
     */
    @EventHandler
    public void onInventoryClick(InventoryClickEvent _event)
    {
        if (!(_event.getView().getTopInventory().getHolder() instanceof EnvoyChest))
        {
            return;
        }
        boolean isInDrop = _event.getRawSlot() >= 0 && _event.getRawSlot() < EnvoyChest.SIZE;
        boolean isPutting = isInDrop ? !TAKING.contains(_event.getAction())
                : _event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY;
        if (isPutting)
        {
            _event.setCancelled(true);
        }
        else if (_event.getWhoClicked() instanceof Player)
        {
            m_envoys.markChanged();
        }
    }

    /**
     * Refuse to drag items over the drop.
     *
     * @param _event the drag
     */
    @EventHandler
    public void onDrag(InventoryDragEvent _event)
    {
        if (_event.getView().getTopInventory().getHolder() instanceof EnvoyChest
                && _event.getRawSlots().stream().anyMatch(slot -> slot < EnvoyChest.SIZE))
        {
            _event.setCancelled(true);
        }
    }

    /**
     * Keep the block of the drop.
     *
     * @param _event the block that a player breaks
     */
    @EventHandler
    public void onBreak(BlockBreakEvent _event)
    {
        if (isCrate(_event.getBlock()))
        {
            _event.setCancelled(true);
        }
    }

    /**
     * Keep the block of the drop, which the game lets another block take the place of.
     *
     * @param _event the block that a player places
     */
    @EventHandler
    public void onPlace(BlockPlaceEvent _event)
    {
        if (isCrate(_event.getBlock()))
        {
            _event.setCancelled(true);
        }
    }

    /**
     * Keep water and lava out of the block of the drop.
     *
     * @param _event the flow
     */
    @EventHandler
    public void onFlow(BlockFromToEvent _event)
    {
        if (isCrate(_event.getToBlock()))
        {
            _event.setCancelled(true);
        }
    }

    /**
     * Keep a bucket from being emptied on the drop.
     *
     * @param _event the bucket that a player empties
     */
    @EventHandler
    public void onBucket(PlayerBucketEmptyEvent _event)
    {
        if (isCrate(_event.getBlock()))
        {
            _event.setCancelled(true);
        }
    }

    /**
     * Keep the block of the drop when its support is not one that the game accepts.
     *
     * @param _event the update of the block
     */
    @EventHandler
    public void onPhysics(BlockPhysicsEvent _event)
    {
        if (isCrate(_event.getBlock()))
        {
            _event.setCancelled(true);
        }
    }

    /**
     * Keep the block of the drop when a creature explodes.
     *
     * @param _event the explosion
     */
    @EventHandler
    public void onExplosion(EntityExplodeEvent _event)
    {
        _event.blockList().removeIf(this::isCrate);
    }

    /**
     * Keep the block of the drop when a block explodes.
     *
     * @param _event the explosion
     */
    @EventHandler
    public void onExplosion(BlockExplodeEvent _event)
    {
        _event.blockList().removeIf(this::isCrate);
    }

    /**
     * Keep pistons away from the drop.
     *
     * @param _event the push
     */
    @EventHandler
    public void onPush(BlockPistonExtendEvent _event)
    {
        keep(_event.getBlocks(), () -> _event.setCancelled(true));
    }

    /**
     * Keep pistons away from the drop.
     *
     * @param _event the pull
     */
    @EventHandler
    public void onPull(BlockPistonRetractEvent _event)
    {
        keep(_event.getBlocks(), () -> _event.setCancelled(true));
    }

    /**
     * Save the drop with the world.
     *
     * @param _event the save of the players
     */
    @EventHandler
    public void onSave(PlayerDataSaveEvent _event)
    {
        m_envoys.save();
    }

    private void keep(List<Block> _moved, Runnable _refuse)
    {
        if (_moved.stream().anyMatch(this::isCrate))
        {
            _refuse.run();
        }
    }

    private boolean isCrate(Block _block)
    {
        return m_envoys.isCrate(BlockPlace.of(_block.getLocation()));
    }
}
