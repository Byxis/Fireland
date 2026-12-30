package fr.byxis.fireland.trade;

import fr.byxis.fireland.items.ItemProvider;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * Items of the tests: a piece of paper that has the identifier as its name.
 */
public final class NamedItems implements ItemProvider
{
    private final Set<String> m_ids;
    private boolean m_isBroken;

    /**
     * Create the items.
     *
     * @param _ids the identifiers that exist
     */
    public NamedItems(Set<String> _ids)
    {
        this.m_ids = Set.copyOf(_ids);
    }

    /**
     * Make every creation fail, like a broken plugin of items.
     */
    public void breakDown()
    {
        m_isBroken = true;
    }

    @Override
    public Optional<ItemStack> create(String _id)
    {
        if (m_isBroken || !m_ids.contains(_id))
        {
            return Optional.empty();
        }
        ItemStack item = new ItemStack(Material.PAPER);
        item.editMeta(meta -> meta.displayName(Component.text(_id)));
        return Optional.of(item);
    }

    @Override
    public Optional<String> identify(ItemStack _item)
    {
        if (!_item.hasItemMeta() || !_item.getItemMeta().hasDisplayName())
        {
            return Optional.empty();
        }
        String name = PlainTextComponentSerializer.plainText().serialize(_item.getItemMeta().displayName());
        return m_ids.contains(name) ? Optional.of(name) : Optional.empty();
    }
}
