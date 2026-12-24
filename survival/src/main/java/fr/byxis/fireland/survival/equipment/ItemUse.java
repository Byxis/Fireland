package fr.byxis.fireland.survival.equipment;

import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.survival.effect.Mortals;
import java.util.Optional;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * A right click with an object of the equipment.
 *
 * @param player who clicked
 * @param hand   the hand that holds the object
 * @param item   the object. Call {@link #replace} after a change
 */
record ItemUse(Player player, EquipmentSlot hand, ItemStack item)
{
    /**
     * Read a click. If it uses the object, the game does nothing else with it, such as placing it on the ground.
     *
     * @param _event the click
     * @param _items recognizes the object
     * @param _id    the identifier of the object
     * @return the use, or empty if the player did something else
     */
    static Optional<ItemUse> of(PlayerInteractEvent _event, ItemCatalog _items, String _id)
    {
        if (!_event.getAction().isRightClick() || _event.getHand() == null || !Mortals.canUseItems(_event.getPlayer())
                || _items.identify(_event.getItem()).filter(_id::equals).isEmpty())
        {
            return Optional.empty();
        }
        _event.setUseItemInHand(Event.Result.DENY);
        return Optional.of(new ItemUse(_event.getPlayer(), _event.getHand(), _event.getItem()));
    }

    /**
     * Put an item in the hand that clicked.
     *
     * @param _item the item, which can be empty
     */
    void replace(ItemStack _item)
    {
        player.getInventory().setItem(hand, _item);
    }
}
