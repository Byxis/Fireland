package fr.byxis.fireland.survival.combat;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.fireland.survival.effect.Mortals;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import java.util.List;
import java.util.OptionalInt;
import java.util.concurrent.Executor;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/**
 * Keep only a few firearms ready to shoot: in the hotbar and in the left hand. One more goes to the rest of the inventory, however
 * it came: a click, a key, an item on the ground, a chest or a command. A full inventory gives another item in exchange, so
 * nothing is ever dropped.
 */
public class FirearmLimit implements Listener
{
    private static final int HOTBAR_SIZE = 9;
    private static final int STORAGE_END = 36;
    private static final int LEFT_HAND = 40;
    /** The slots ready to shoot, the ones that are emptied first at the beginning. */
    private static final List<Integer> READY = List.of(LEFT_HAND, 8, 7, 6, 5, 4, 3, 2, 1, 0);

    private final ItemCatalog m_items;
    private final int m_limit;
    private final Messages m_messages;
    private final Executor m_nextTick;

    /**
     * Create the listener.
     *
     * @param _items    recognizes the firearms
     * @param _limit    how many firearms can be ready
     * @param _messages the texts
     * @param _nextTick runs a task on the main thread at the next tick, when the game has finished to move the items
     */
    public FirearmLimit(ItemCatalog _items, int _limit, Messages _messages, Executor _nextTick)
    {
        this.m_items = _items;
        this.m_limit = _limit;
        this.m_messages = _messages;
        this.m_nextTick = _nextTick;
    }

    /**
     * Put away a firearm that is one too many.
     *
     * @param _event the change of a slot
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onChange(PlayerInventorySlotChangeEvent _event)
    {
        check(_event.getPlayer(), _event.getSlot(), _event.getOldItemStack(), _event.getNewItemStack());
    }

    /**
     * Put away the firearms that a player already had before this limit.
     *
     * @param _event the connection
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent _event)
    {
        m_nextTick.execute(() -> READY.forEach(slot -> putAway(_event.getPlayer(), slot)));
    }

    /**
     * Look at a slot that changed. A firearm that changes itself, as at each shot, is not a new one.
     *
     * @param _player the player
     * @param _slot   the slot in their inventory
     * @param _before what it held
     * @param _after  what it holds now
     */
    void check(Player _player, int _slot, ItemStack _before, ItemStack _after)
    {
        if (READY.contains(_slot) && isFirearm(_after) && !isFirearm(_before))
        {
            m_nextTick.execute(() -> putAway(_player, _slot));
        }
    }

    private void putAway(Player _player, int _slot)
    {
        PlayerInventory inventory = _player.getInventory();
        ItemStack firearm = inventory.getItem(_slot);
        if (!Mortals.isMortal(_player) || !isFirearm(firearm)
                || READY.stream().filter(slot -> isFirearm(inventory.getItem(slot))).count() <= m_limit)
        {
            return;
        }
        findPlace(inventory).ifPresent(place ->
        {
            inventory.setItem(_slot, inventory.getItem(place));
            inventory.setItem(place, firearm);
            m_messages.error(_player, SurvivalMessage.TOO_MANY_FIREARMS,
                    Placeholder.component("limit", Component.text(m_limit)));
        });
    }

    private OptionalInt findPlace(PlayerInventory _inventory)
    {
        OptionalInt free = findStorage(slot -> isEmpty(_inventory.getItem(slot)));
        return free.isPresent() ? free : findStorage(slot -> !isFirearm(_inventory.getItem(slot)));
    }

    private static OptionalInt findStorage(IntPredicate _condition)
    {
        return IntStream.range(HOTBAR_SIZE, STORAGE_END).filter(_condition).findFirst();
    }

    private static boolean isEmpty(ItemStack _item)
    {
        return _item == null || _item.isEmpty();
    }

    private boolean isFirearm(ItemStack _item)
    {
        return m_items.identify(_item).map(m_items::categoryOf).filter(ItemCategory.FIREARM::equals).isPresent();
    }
}
