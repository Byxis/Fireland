package fr.byxis.fireland.faction.bunker;

import fr.byxis.fireland.common.event.Deed;
import fr.byxis.fireland.common.event.PlayerDeedEvent;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.items.ItemCatalog;
import java.util.Optional;
import java.util.function.IntConsumer;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Gives what the machines of the bunkers made.
 */
public class BunkerMachines
{
    private final Bunkers m_bunkers;
    private final Visits m_visits;
    private final ItemCatalog m_items;

    /**
     * Create the service.
     *
     * @param _bunkers the bunkers
     * @param _visits  who is inside
     * @param _items   creates the items
     */
    public BunkerMachines(Bunkers _bunkers, Visits _visits, ItemCatalog _items)
    {
        this.m_bunkers = _bunkers;
        this.m_visits = _visits;
        this.m_items = _items;
    }

    /**
     * Count what a machine holds.
     *
     * @param _bunker  the bunker
     * @param _product what the machine makes
     * @return the items that can be taken now
     */
    public int count(Bunker _bunker, Product _product)
    {
        return _bunker.stocks().get(_product.item()).count(_product, _bunker.level(), m_bunkers.now());
    }

    /**
     * Get the name of an item that a machine makes.
     *
     * @param _product what the machine makes
     * @return the name of the item, or its identifier if the item does not exist now
     */
    public Component nameOf(Product _product)
    {
        return m_items.create(_product.item(), 1).map(item -> item.getItemMeta().displayName())
                .orElseGet(() -> Component.text(_product.item()));
    }

    /**
     * Give a player what a machine holds. What does not fit in the inventory stays in the machine.
     *
     * @param _player  the member or the staff, who is inside
     * @param _product what the machine makes
     * @param _onTaken receives how many items were given
     * @return why nothing is given, or empty if it is done
     */
    public Optional<MessageKey> take(Player _player, Product _product, IntConsumer _onTaken)
    {
        Optional<Bunker> found = m_visits.usableBunkerOf(_player);
        if (found.isEmpty())
        {
            return Optional.of(BunkerRefusal.VISITOR);
        }
        Bunker bunker = found.get();
        int count = count(bunker, _product);
        if (count == 0)
        {
            return Optional.of(BunkerRefusal.MACHINE_EMPTY);
        }
        Optional<ItemStack> items = m_items.create(_product.item(), count);
        if (items.isEmpty())
        {
            return Optional.of(BunkerRefusal.ITEM_UNAVAILABLE);
        }
        int left = _player.getInventory().addItem(items.get()).values().stream().mapToInt(ItemStack::getAmount).sum();
        if (left == count)
        {
            return Optional.of(BunkerRefusal.INVENTORY_FULL);
        }
        m_bunkers.put(bunker.withStock(_product.item(), bunker.stocks().get(_product.item())
                .take(_product, bunker.level(), m_bunkers.now(), count - left)));
        _onTaken.accept(count - left);
        new PlayerDeedEvent(_player, Deed.TOOK_BUNKER_PRODUCT).callEvent();
        return Optional.empty();
    }
}
