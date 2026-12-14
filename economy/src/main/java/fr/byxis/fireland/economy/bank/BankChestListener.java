package fr.byxis.fireland.economy.bank;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.EconomyMessage;
import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.Executor;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/**
 * Save the chests that close, and keep the locked slots from receiving items.
 */
public class BankChestListener implements Listener
{
    /** The actions that only take items out of a slot. */
    private static final Set<InventoryAction> TAKING = EnumSet.of(InventoryAction.NOTHING, InventoryAction.PICKUP_ALL,
            InventoryAction.PICKUP_HALF, InventoryAction.PICKUP_SOME, InventoryAction.PICKUP_ONE,
            InventoryAction.MOVE_TO_OTHER_INVENTORY, InventoryAction.COLLECT_TO_CURSOR,
            InventoryAction.DROP_ALL_SLOT, InventoryAction.DROP_ONE_SLOT);

    private final BankChests m_chests;
    private final BankMenu m_menu;
    private final Messages m_messages;
    private final Executor m_nextTick;

    /**
     * Create the listener.
     *
     * @param _chests   saves the chests
     * @param _menu     the menu shown after a chest
     * @param _messages the texts
     * @param _nextTick runs a task at the next tick, because the game does not support opening an inventory while
     *                  another one closes
     */
    public BankChestListener(BankChests _chests, BankMenu _menu, Messages _messages, Executor _nextTick)
    {
        this.m_chests = _chests;
        this.m_menu = _menu;
        this.m_messages = _messages;
        this.m_nextTick = _nextTick;
    }

    /**
     * Refuse an item put in a locked slot.
     *
     * @param _event the click
     */
    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent _event)
    {
        if (!(_event.getView().getTopInventory().getHolder() instanceof BankChest chest)
                || !chest.hasLockedSlots())
        {
            return;
        }
        boolean isInChest = chest.getInventory().equals(_event.getClickedInventory());
        boolean isPutInLockedSlot = isInChest
                ? chest.isLocked(_event.getSlot()) && !TAKING.contains(_event.getAction())
                : _event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY;
        if (isPutInLockedSlot)
        {
            _event.setCancelled(true);
            m_messages.error(_event.getWhoClicked(), EconomyMessage.BANK_SLOT_LOCKED);
        }
    }

    /**
     * Refuse an item spread over a locked slot.
     *
     * @param _event the drag
     */
    @EventHandler(ignoreCancelled = true)
    public void onDrag(InventoryDragEvent _event)
    {
        if (_event.getView().getTopInventory().getHolder() instanceof BankChest chest
                && _event.getRawSlots().stream().anyMatch(chest::isLocked))
        {
            _event.setCancelled(true);
            m_messages.error(_event.getWhoClicked(), EconomyMessage.BANK_SLOT_LOCKED);
        }
    }

    /**
     * Save the chest, then show the menu again if the player closed it.
     *
     * @param _event the inventory that closes
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent _event)
    {
        if (!(_event.getInventory().getHolder() instanceof BankChest chest)
                || !(_event.getPlayer() instanceof Player player))
        {
            return;
        }
        m_chests.save(chest);
        if (_event.getReason() == InventoryCloseEvent.Reason.PLAYER)
        {
            player.playSound(player.getLocation(), "minecraft:entity.villager.yes", SoundCategory.AMBIENT, 1, 1);
            m_nextTick.execute(() -> m_menu.reopen(player));
        }
    }
}
