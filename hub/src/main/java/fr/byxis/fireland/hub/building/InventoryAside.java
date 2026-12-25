package fr.byxis.fireland.hub.building;

import fr.byxis.fireland.core.session.HeldItems;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * The inventories and the potion effects of the game that wait for the builders. Each one is written on its player, in the same file as the
 * inventory that they hold, so a crash can neither copy nor lose an item.
 */
public class InventoryAside
{
    private final NamespacedKey m_key;
    private final EffectsAside m_effects;
    private final Logger m_logger;

    /**
     * Create the access.
     *
     * @param _plugin the plugin that owns the data
     */
    public InventoryAside(Plugin _plugin)
    {
        this.m_key = new NamespacedKey(_plugin, "build-inventory");
        this.m_effects = new EffectsAside(_plugin);
        this.m_logger = _plugin.getLogger();
    }

    /**
     * Put the whole inventory of a player aside, with the armor, the left hand and the effects. They have nothing after that.
     *
     * @param _player the player
     */
    public void put(Player _player)
    {
        _player.getPersistentDataContainer().set(m_key, PersistentDataType.BYTE_ARRAY,
                ItemStack.serializeItemsAsBytes(_player.getInventory().getContents()));
        _player.getInventory().clear();
        m_effects.put(_player);
    }

    /**
     * Read the inventory of a player, without giving it back.
     *
     * @param _player the player
     * @return every slot, or empty if it cannot be read. It then stays on the player
     */
    @SuppressWarnings("PMD.AvoidCatchingGenericException")
    public Optional<ItemStack[]> read(Player _player)
    {
        try
        {
            byte[] items = _player.getPersistentDataContainer().get(m_key, PersistentDataType.BYTE_ARRAY);
            if (items == null)
            {
                throw new IllegalStateException("No inventory was put aside");
            }
            return Optional.of(ItemStack.deserializeItemsFromBytes(items));
        }
        catch (RuntimeException _exception)
        {
            m_logger.log(Level.SEVERE, _exception,
                    () -> "The inventory that " + _player.getName() + " put aside cannot be read. It stays in their file");
            return Optional.empty();
        }
    }

    /**
     * Replace what a player holds, and their effects, with their own ones, which do not wait any more. What was on their cursor at
     * a disconnection comes from the creative mode too, so it is lost.
     *
     * @param _player the player
     * @param _items  what {@link #read} gave
     */
    public void giveBack(Player _player, ItemStack... _items)
    {
        _player.getInventory().setContents(_items);
        _player.getPersistentDataContainer().remove(m_key);
        _player.getPersistentDataContainer().remove(HeldItems.KEY);
        m_effects.giveBack(_player);
    }
}
