package fr.byxis.fireland.survival.backpack;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.session.PlayerDataSaveEvent;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.fireland.survival.effect.Mortals;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;

/**
 * Open the backpacks, and decide where they and their items can go: no backpack in another one, only ammunition in a belt, and a
 * filled one stays with its player, except in the chests that accept it.
 */
class BackpackListener implements Listener
{
    /** The actions of the vanilla bundle, which a backpack must never do. */
    private static final Set<InventoryAction> BUNDLE_ACTIONS = EnumSet.of(InventoryAction.PICKUP_FROM_BUNDLE,
            InventoryAction.PICKUP_ALL_INTO_BUNDLE, InventoryAction.PICKUP_SOME_INTO_BUNDLE,
            InventoryAction.PLACE_FROM_BUNDLE, InventoryAction.PLACE_ALL_INTO_BUNDLE, InventoryAction.PLACE_SOME_INTO_BUNDLE);
    private static final Set<InventoryAction> PLACES = EnumSet.of(InventoryAction.PLACE_ALL, InventoryAction.PLACE_SOME,
            InventoryAction.PLACE_ONE, InventoryAction.SWAP_WITH_CURSOR, InventoryAction.PLACE_FROM_BUNDLE);
    /** The inventory of the player, alone on the screen. */
    private static final Set<InventoryType> OWN_INVENTORY = EnumSet.of(InventoryType.CRAFTING, InventoryType.CREATIVE,
            InventoryType.PLAYER);

    private final Backpacks m_backpacks;
    private final Predicate<InventoryView> m_acceptsFilled;
    private final Messages m_messages;

    /**
     * Create the listener.
     *
     * @param _backpacks     the backpacks
     * @param _acceptsFilled tells if a player looks at a chest where a filled backpack can go
     * @param _messages      the texts
     */
    BackpackListener(Backpacks _backpacks, Predicate<InventoryView> _acceptsFilled, Messages _messages)
    {
        this.m_backpacks = _backpacks;
        this.m_acceptsFilled = _acceptsFilled;
        this.m_messages = _messages;
    }

    /**
     * Open a backpack with a right click of the main hand.
     *
     * @param _event the click
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent _event)
    {
        if (!_event.getAction().isRightClick() || !m_backpacks.isBackpack(_event.getItem())
                || !Mortals.canUseItems(_event.getPlayer()))
        {
            return;
        }
        _event.setCancelled(true);
        if (_event.getHand() == EquipmentSlot.HAND)
        {
            m_backpacks.open(_event.getPlayer());
        }
    }

    /**
     * Refuse the moves that would lose a backpack or its items.
     *
     * @param _event the click
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClick(InventoryClickEvent _event)
    {
        ItemStack current = _event.getCurrentItem();
        ItemStack swapped = swappedItem(_event);
        if (BUNDLE_ACTIONS.contains(_event.getAction())
                && (m_backpacks.isBackpack(current) || m_backpacks.isBackpack(_event.getCursor()))
                || _event.getView().getTopInventory().getHolder() instanceof Backpack backpack
                && isLocked(_event, backpack, current, swapped))
        {
            _event.setCancelled(true);
            return;
        }
        checkStorage(_event, _event.getView(), itemPutAbove(_event, current, swapped));
    }

    private boolean isLocked(InventoryClickEvent _event, Backpack _backpack, ItemStack _current, ItemStack _swapped)
    {
        return !m_backpacks.isCarrying(_event.getWhoClicked(), _backpack.number())
                || isAbove(_event) && _backpack.isBorder(_event.getRawSlot())
                || hasNumber(_current, _backpack.number()) || hasNumber(_swapped, _backpack.number());
    }

    private boolean hasNumber(ItemStack _item, UUID _number)
    {
        return m_backpacks.isBackpack(_item) && BackpackItem.number(_item).filter(_number::equals).isPresent();
    }

    /**
     * Refuse to spread a backpack where it cannot go.
     *
     * @param _event the drag
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent _event)
    {
        InventoryView view = _event.getView();
        if (view.getTopInventory().getHolder() instanceof Backpack backpack
                && !m_backpacks.isCarrying(_event.getWhoClicked(), backpack.number()))
        {
            _event.setCancelled(true);
        }
        else if (_event.getRawSlots().stream().anyMatch(slot -> slot < view.getTopInventory().getSize()))
        {
            checkStorage(_event, view, _event.getOldCursor());
        }
    }

    /**
     * Write on a backpack what it contains when it closes.
     *
     * @param _event the inventory that closes
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent _event)
    {
        if (_event.getInventory().getHolder() instanceof Backpack backpack && _event.getPlayer() instanceof Player player)
        {
            m_backpacks.close(player, backpack);
        }
    }

    /**
     * Never drop the preview of a backpack that is destroyed on the ground: its items are only copies. The game rounds
     * the health of an item down, so it is destroyed below one.
     *
     * @param _event the damage
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDestroy(EntityDamageEvent _event)
    {
        if (_event.getEntity() instanceof Item dropped && dropped.getHealth() - _event.getFinalDamage() < 1
                && m_backpacks.isBackpack(dropped.getItemStack()))
        {
            ItemStack backpack = dropped.getItemStack();
            BackpackItem.hidePreview(backpack);
            dropped.setItemStack(backpack);
        }
    }

    /**
     * Save the backpacks at the same moment as the inventories.
     *
     * @param _event the save, which concerns everybody
     */
    @EventHandler
    public void onSave(PlayerDataSaveEvent _event)
    {
        m_backpacks.saveAll();
    }

    private void checkStorage(Cancellable _event, InventoryView _view, ItemStack _item)
    {
        if (_item == null || _item.isEmpty() || OWN_INVENTORY.contains(_view.getTopInventory().getType()))
        {
            return;
        }
        if (_view.getTopInventory().getHolder() instanceof Backpack backpack)
        {
            checkContent(_event, _view, backpack, _item);
        }
        else if (m_backpacks.isBackpack(_item) && BackpackItem.isFilled(_item) && !m_acceptsFilled.test(_view))
        {
            refuse(_event, _view, SurvivalMessage.BACKPACK_FILLED);
        }
    }

    private void checkContent(Cancellable _event, InventoryView _view, Backpack _backpack, ItemStack _item)
    {
        if (m_backpacks.isBackpack(_item))
        {
            refuse(_event, _view, SurvivalMessage.BACKPACK_INSIDE_ANOTHER);
        }
        else if (!m_backpacks.accepts(_backpack, _item))
        {
            refuse(_event, _view, SurvivalMessage.BACKPACK_AMMUNITION_ONLY);
        }
    }

    private void refuse(Cancellable _event, InventoryView _view, MessageKey _reason)
    {
        _event.setCancelled(true);
        m_messages.error(_view.getPlayer(), _reason);
    }

    /**
     * Find the item that a click moves into the inventory above the one of the player.
     *
     * @param _event   the click
     * @param _current the item in the clicked slot
     * @param _swapped the item that a key of the keyboard moves
     * @return the item, or null if none goes there
     */
    private static ItemStack itemPutAbove(InventoryClickEvent _event, ItemStack _current, ItemStack _swapped)
    {
        if (!isAbove(_event))
        {
            return _event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY ? _current : null;
        }
        return PLACES.contains(_event.getAction()) ? _event.getCursor() : _swapped;
    }

    private static ItemStack swappedItem(InventoryClickEvent _event)
    {
        if (_event.getClick() == ClickType.SWAP_OFFHAND)
        {
            return _event.getWhoClicked().getInventory().getItemInOffHand();
        }
        return _event.getClick() == ClickType.NUMBER_KEY
                ? _event.getWhoClicked().getInventory().getItem(_event.getHotbarButton()) : null;
    }

    private static boolean isAbove(InventoryClickEvent _event)
    {
        return _event.getRawSlot() >= 0 && _event.getRawSlot() < _event.getView().getTopInventory().getSize();
    }
}
