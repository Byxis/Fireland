package fr.byxis.fireland.survival.equipment;

import fr.byxis.fireland.items.ItemCatalog;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/**
 * The lamp as an item: its two looks and its battery.
 */
public final class Lamp
{
    /** The identifier of the lamp. */
    static final String ID = "flashlight";

    private static final Material ON = Material.END_ROD;
    private static final Material OFF = Material.RABBIT_HIDE;
    private static final int OFF_MODEL = 1;

    private Lamp()
    {
    }

    /**
     * Tell if an item is a lamp that is on.
     *
     * @param _item  the item
     * @param _items recognizes the lamp
     * @return false for an ordinary end rod
     */
    public static boolean isOn(ItemStack _item, ItemCatalog _items)
    {
        return _item.getType() == ON && _items.identify(_item).filter(ID::equals).isPresent();
    }

    /**
     * Tell if a player holds a lamp that is on, in one of the two hands.
     *
     * @param _inventory what the player carries
     * @param _items     recognizes the lamp
     * @return false for a lamp that is not in a hand
     */
    public static boolean isHeld(PlayerInventory _inventory, ItemCatalog _items)
    {
        return isOn(_inventory.getItemInMainHand(), _items) || isOn(_inventory.getItemInOffHand(), _items);
    }

    /**
     * Turn a lamp on or off. It stays off when its battery is empty.
     *
     * @param _lamp the lamp
     * @return the lamp in its new state
     */
    static ItemStack toggle(ItemStack _lamp)
    {
        return _lamp.getType() == ON || Durability.of(_lamp) <= 0 ? turnOff(_lamp) : _lamp.withType(ON);
    }

    /**
     * Use the battery of a lamp that is on. The lamp turns off when nothing is left.
     *
     * @param _lamp   the lamp
     * @param _amount what the battery loses, in percent
     * @return the lamp in its new state
     */
    static ItemStack drain(ItemStack _lamp, double _amount)
    {
        return Durability.lower(_lamp, _amount) ? turnOff(_lamp) : _lamp;
    }

    private static ItemStack turnOff(ItemStack _lamp)
    {
        ItemStack lamp = _lamp.withType(OFF);
        lamp.editMeta(meta -> meta.setCustomModelData(OFF_MODEL));
        return lamp;
    }
}
