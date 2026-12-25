package fr.byxis.fireland.hub.moderation.sheet;

import fr.byxis.fireland.core.menu.MenuItems;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.DragType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;

/**
 * Moves the items between a sheet and the inventory of its moderator, with the clicks of a chest. The sheet only shows copies: each
 * click changes the real inventories at once, so an item is never in two places. The item of the cursor is nowhere else, and
 * {@link #close()} gives it to the moderator at the end of the sheet. During a save, {@code HeldItems} saves it with the moderator.
 */
class SheetItems implements MenuItems
{
    private static final int STORAGE_SIZE = 36;
    private static final int LEFT_HAND = 40;

    private final Player m_moderator;
    private final Belongings m_theirs;
    private final Belongings m_mine;
    private final ItemDesk m_desk;
    private final MoveLedger m_ledger;

    /**
     * Create the clicks of a sheet.
     *
     * @param _moderator the reader
     * @param _theirs    the items of the player
     * @param _desk      the sheet
     */
    SheetItems(Player _moderator, Belongings _theirs, ItemDesk _desk)
    {
        this.m_moderator = _moderator;
        this.m_theirs = _theirs;
        this.m_mine = new CarriedItems(_moderator);
        this.m_desk = _desk;
        this.m_ledger = new MoveLedger(_theirs);
    }

    @Override
    public boolean click(InventoryClickEvent _event)
    {
        if (_event.getClickedInventory() == null)
        {
            return true;
        }
        Optional<Place> clicked = placeAt(_event.getView(), _event.getRawSlot());
        if (clicked.isEmpty())
        {
            return false;
        }
        Place place = clicked.get();
        Optional<SheetMessage> refusal = m_desk.refusal();
        if (refusal.isPresent())
        {
            m_desk.refuse(refusal.get());
        }
        else if (place.isReadable() && isUpToDate(place, _event))
        {
            if (isTheirs(place))
            {
                m_desk.release(place.item());
            }
            move(() -> run(place, _event));
        }
        m_desk.refresh();
        return true;
    }

    private void move(Runnable _move)
    {
        m_ledger.measure(_move);
        if (cursor().isEmpty())
        {
            m_ledger.settle(m_desk::record);
        }
    }

    private void run(Place _place, InventoryClickEvent _event)
    {
        switch (_event.getClick())
        {
            case LEFT -> clickWithCursor(_place, false);
            case RIGHT -> clickWithCursor(_place, true);
            case SHIFT_LEFT, SHIFT_RIGHT -> send(_place);
            case DOUBLE_CLICK -> collect(_place);
            case NUMBER_KEY -> swap(_place, new Place(m_mine, _event.getHotbarButton()));
            case SWAP_OFFHAND -> swap(_place, new Place(m_mine, LEFT_HAND));
            default ->
            {
            }
        }
    }

    private Optional<Place> placeAt(InventoryView _view, int _rawSlot)
    {
        if (_rawSlot >= _view.getTopInventory().getSize())
        {
            return Optional.of(new Place(m_mine, _view.convertSlot(_rawSlot)));
        }
        OptionalInt slot = SheetLayout.inventorySlot(_rawSlot);
        return slot.isPresent() ? Optional.of(new Place(m_theirs, slot.getAsInt())) : Optional.empty();
    }

    private boolean isTheirs(Place _place)
    {
        return _place.items() == m_theirs;
    }

    private boolean isUpToDate(Place _place, InventoryClickEvent _event)
    {
        ItemStack shown = Objects.requireNonNullElseGet(_event.getCurrentItem(), ItemStack::empty);
        ItemStack real = _place.item();
        return !isTheirs(_place) || shown.isEmpty() && real.isEmpty() || shown.equals(real);
    }

    private ItemStack cursor()
    {
        return m_moderator.getItemOnCursor().clone();
    }

    private void clickWithCursor(Place _place, boolean _isRight)
    {
        ItemStack cursor = cursor();
        ItemStack item = _place.item();
        if (cursor.isEmpty())
        {
            pick(_place, _isRight ? (item.getAmount() + 1) / 2 : item.getAmount());
        }
        else if (item.isEmpty() || item.isSimilar(cursor))
        {
            put(_place, _isRight ? 1 : cursor.getAmount());
        }
        else if (cursor.getAmount() <= _place.limitFor(cursor))
        {
            _place.set(cursor);
            m_moderator.setItemOnCursor(item);
        }
    }

    private void pick(Place _place, int _amount)
    {
        ItemStack item = _place.item();
        if (_amount > 0)
        {
            _place.set(ItemTransfer.withAmount(item, item.getAmount() - _amount));
            m_moderator.setItemOnCursor(item.asQuantity(ItemTransfer.amountOf(cursor()) + _amount));
        }
    }

    private void put(Place _place, int _amount)
    {
        ItemStack cursor = cursor();
        int moved = Math.min(Math.min(_amount, cursor.getAmount()), _place.freeFor(cursor));
        if (moved > 0)
        {
            _place.set(cursor.asQuantity(ItemTransfer.amountOf(_place.item()) + moved));
            m_moderator.setItemOnCursor(ItemTransfer.withAmount(cursor, cursor.getAmount() - moved));
        }
    }

    private void send(Place _from)
    {
        ItemStack item = _from.item();
        Belongings receiver = isTheirs(_from) ? m_mine : m_theirs;
        if (!item.isEmpty() && ItemTransfer.move(_from.items(), _from.slot(), item.getAmount(), receiver) == 0)
        {
            m_desk.refuse(isTheirs(_from) ? SheetMessage.FULL_MODERATOR : SheetMessage.FULL_PLAYER);
        }
    }

    private void swap(Place _first, Place _second)
    {
        ItemStack first = _first.item();
        ItemStack second = _second.item();
        if (ItemTransfer.amountOf(first) <= _second.limitFor(first) && ItemTransfer.amountOf(second) <= _first.limitFor(second))
        {
            _first.set(second);
            _second.set(first);
        }
    }

    private void collect(Place _clicked)
    {
        if (cursor().isEmpty() || !_clicked.item().isEmpty())
        {
            return;
        }
        List<Place> places = Stream.concat(
                IntStream.range(0, SheetLayout.INVENTORY_SIZE).mapToObj(slot -> new Place(m_theirs, slot)),
                IntStream.range(0, STORAGE_SIZE).mapToObj(slot -> new Place(m_mine, slot))).filter(Place::isReadable).toList();
        for (boolean isFull : List.of(false, true))
        {
            for (Place place : places)
            {
                ItemStack cursor = cursor();
                ItemStack item = place.item();
                if (item.isSimilar(cursor) && item.getAmount() >= item.getMaxStackSize() == isFull)
                {
                    pick(place, Math.min(item.getAmount(), cursor.getMaxStackSize() - cursor.getAmount()));
                }
            }
        }
    }

    @Override
    public void drag(InventoryDragEvent _event)
    {
        ItemStack cursor = cursor();
        if (m_desk.refusal().isEmpty() && !cursor.isEmpty())
        {
            int amount = _event.getType() == DragType.SINGLE ? 1 : cursor.getAmount() / _event.getRawSlots().size();
            move(() -> _event.getRawSlots().stream().sorted().flatMap(slot -> placeAt(_event.getView(), slot).stream())
                    .filter(Place::isReadable).forEach(place -> put(place, amount)));
        }
        m_desk.refresh();
    }

    /**
     * Give the item of the cursor to the moderator. If their inventory is full, it goes to the player, or else on the ground.
     */
    @Override
    public void close()
    {
        if (!cursor().isEmpty())
        {
            move(this::putAway);
        }
    }

    private void putAway()
    {
        ItemStack cursor = cursor();
        m_moderator.setItemOnCursor(ItemStack.empty());
        int left = ItemTransfer.add(cursor, cursor.getAmount(), m_mine);
        if (left > 0 && m_desk.refusal().isEmpty())
        {
            left = ItemTransfer.add(cursor, left, m_theirs);
        }
        if (left > 0)
        {
            m_moderator.getWorld().dropItem(m_moderator.getLocation(), cursor.asQuantity(left));
        }
    }

    private record Place(Belongings items, int slot)
    {
        private ItemStack item()
        {
            return items.at(slot);
        }

        private void set(ItemStack _item)
        {
            items.set(slot, _item);
        }

        private boolean isReadable()
        {
            return items.isReadable(slot);
        }

        private int limitFor(ItemStack _item)
        {
            return SheetLayout.limitOf(slot, _item);
        }

        private int freeFor(ItemStack _item)
        {
            ItemStack item = item();
            return item.isEmpty() || item.isSimilar(_item) ? limitFor(_item) - ItemTransfer.amountOf(item) : 0;
        }
    }
}
