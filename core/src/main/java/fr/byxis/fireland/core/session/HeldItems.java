package fr.byxis.fireland.core.session;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.BeaconInventory;
import org.bukkit.inventory.CartographyInventory;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.EnchantingInventory;
import org.bukkit.inventory.GrindstoneInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.LoomInventory;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.inventory.SmithingInventory;
import org.bukkit.inventory.StonecutterInventory;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * The items that a player holds outside their inventory: on the cursor, or in the slots of a workstation such as a crafting table.
 * The server never saves them, so they are written in the data of the player, in the same file as the inventory.
 */
public class HeldItems
{
    /** Where the items are in the data of a player. Read them with {@link #decode}. */
    public static final NamespacedKey KEY = new NamespacedKey("fireland", "held_items");

    /**
     * Save the players with what they hold, without moving any item.
     *
     * @param _savePlayers writes the connected players
     */
    public void saveWith(Runnable _savePlayers)
    {
        Collection<? extends Player> players = List.copyOf(Bukkit.getOnlinePlayers());
        players.forEach(this::write);
        try
        {
            _savePlayers.run();
        }
        finally
        {
            players.forEach(player -> player.getPersistentDataContainer().remove(KEY));
        }
    }

    /**
     * Move what a player holds to their data, before the server throws it on the ground.
     *
     * @param _player the player who leaves
     */
    void setAside(Player _player)
    {
        write(_player);
        _player.setItemOnCursor(null);
        Inventory station = _player.getOpenInventory().getTopInventory();
        slotsOf(station).forEach(slot -> station.setItem(slot, null));
    }

    /**
     * Give a player what they held at their last save. What does not fit in the inventory falls at their feet, for them alone.
     *
     * @param _player the player who is back
     */
    void giveBack(Player _player)
    {
        _player.getInventory().addItem(take(_player)).values().forEach(item ->
                _player.getWorld().dropItem(_player.getLocation(), item, dropped -> dropped.setOwner(_player.getUniqueId())));
    }

    /**
     * Throw on the ground what was set aside, like the inventory of a dead player.
     *
     * @param _player the player who died by leaving
     */
    void drop(Player _player)
    {
        Stream.of(take(_player)).forEach(item -> _player.getWorld().dropItemNaturally(_player.getLocation(), item));
    }

    private void write(Player _player)
    {
        Inventory station = _player.getOpenInventory().getTopInventory();
        List<ItemStack> held = Stream.concat(Stream.of(_player.getItemOnCursor()), slotsOf(station).mapToObj(station::getItem))
                .filter(Objects::nonNull).filter(item -> !item.isEmpty()).toList();
        if (!held.isEmpty())
        {
            _player.getPersistentDataContainer().set(KEY, PersistentDataType.BYTE_ARRAY,
                    ItemStack.serializeItemsAsBytes(Stream.concat(Stream.of(read(_player)), held.stream()).toList()));
        }
    }

    private ItemStack[] take(Player _player)
    {
        ItemStack[] items = read(_player);
        _player.getPersistentDataContainer().remove(KEY);
        return items;
    }

    private ItemStack[] read(Player _player)
    {
        PersistentDataContainer data = _player.getPersistentDataContainer();
        byte[] items = data.get(KEY, PersistentDataType.BYTE_ARRAY);
        return items == null ? new ItemStack[0] : decode(items);
    }

    /**
     * Read the items in the data of a player.
     *
     * @param _data the content of {@link #KEY}
     * @return the items
     * @throws RuntimeException if the server cannot read them
     */
    public static ItemStack[] decode(byte[] _data)
    {
        return ItemStack.deserializeItemsFromBytes(_data);
    }

    /**
     * Find the slots that hold items of the player. The result is not one of them, because it does not exist until it is taken.
     *
     * @param _station the open inventory
     * @return the slots, none if it is not a workstation
     */
    private IntStream slotsOf(Inventory _station)
    {
        return switch (_station)
        {
            case CraftingInventory crafting -> IntStream.range(1, crafting.getSize());
            case EnchantingInventory enchanting -> IntStream.range(0, enchanting.getSize());
            case BeaconInventory beacon -> IntStream.range(0, beacon.getSize());
            case AnvilInventory anvil -> slotsBeforeResult(anvil);
            case CartographyInventory cartography -> slotsBeforeResult(cartography);
            case GrindstoneInventory grindstone -> slotsBeforeResult(grindstone);
            case LoomInventory loom -> slotsBeforeResult(loom);
            case MerchantInventory merchant -> slotsBeforeResult(merchant);
            case SmithingInventory smithing -> slotsBeforeResult(smithing);
            case StonecutterInventory stonecutter -> slotsBeforeResult(stonecutter);
            default -> IntStream.empty();
        };
    }

    private IntStream slotsBeforeResult(Inventory _station)
    {
        return IntStream.range(0, _station.getSize() - 1);
    }
}
