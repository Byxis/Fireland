package fr.byxis.fireland.core.item;

import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * The items that Fireland defines itself. They carry their identifier in their hidden data, which a player cannot
 * change.
 */
public class CustomItemProvider implements ItemProvider
{
    private static final NamespacedKey IDENTIFIER = new NamespacedKey("fireland", "item");

    private final Map<String, CustomItem> m_items;
    private final Logger m_logger;
    private final Set<String> m_removed = new HashSet<>();

    /**
     * Create the source.
     *
     * @param _items  the definition of each item, by identifier
     * @param _logger where the items that do not exist any more are written
     */
    public CustomItemProvider(Map<String, CustomItem> _items, Logger _logger)
    {
        this.m_items = Map.copyOf(_items);
        this.m_logger = _logger;
    }

    @Override
    public Optional<ItemStack> create(String _id)
    {
        return Optional.ofNullable(m_items.get(_id)).map(definition -> build(_id, definition));
    }

    @Override
    public Optional<String> identify(ItemStack _item)
    {
        String id = _item.getPersistentDataContainer().get(IDENTIFIER, PersistentDataType.STRING);
        if (id != null && !m_items.containsKey(id))
        {
            warnOnce(id);
            return Optional.empty();
        }
        return Optional.ofNullable(id);
    }

    private void warnOnce(String _id)
    {
        if (m_removed.add(_id))
        {
            m_logger.warning("A player still has the item " + _id + ", which does not exist any more");
        }
    }

    private static ItemStack build(String _id, CustomItem _definition)
    {
        ItemStack item = ItemStack.of(_definition.material());
        item.editMeta(meta -> describe(meta, _id, _definition));
        return item;
    }

    private static void describe(ItemMeta _meta, String _id, CustomItem _definition)
    {
        _meta.displayName(withoutItalic(_definition.name()));
        _meta.lore(_definition.lore().stream().map(CustomItemProvider::withoutItalic).toList());
        _meta.setMaxStackSize(_definition.stackSize());
        if (_definition.model() > 0)
        {
            _meta.setCustomModelData(_definition.model());
        }
        _meta.getPersistentDataContainer().set(IDENTIFIER, PersistentDataType.STRING, _id);
    }

    private static Component withoutItalic(Component _text)
    {
        return _text.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}
