package fr.byxis.fireland.loot;

import com.codisimus.plugins.phatloots.PhatLoot;
import com.codisimus.plugins.phatloots.loot.Item;
import com.codisimus.plugins.phatloots.loot.Loot;
import com.codisimus.plugins.phatloots.loot.LootCollection;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.bukkit.inventory.ItemStack;

/**
 * Replace the items of PhatLoots that were made before the catalog, because the game only recognizes the items of the
 * catalog. This class needs the PhatLoots plugin.
 */
public class LootConverter
{
    private final ItemMatcher m_matcher;
    private final List<PhatLoot> m_changed = new ArrayList<>();
    private final Set<String> m_unknown = new TreeSet<>();
    private int m_converted;

    /**
     * Create a converter, for one conversion.
     *
     * @param _matcher finds the new items
     */
    public LootConverter(ItemMatcher _matcher)
    {
        this.m_matcher = _matcher;
    }

    /**
     * Replace the items in memory. Nothing is saved.
     *
     * @param _loots the loots to convert
     * @return what changed and what must be checked by hand
     */
    public LootConversion convert(Collection<PhatLoot> _loots)
    {
        for (PhatLoot loot : _loots)
        {
            int before = m_converted;
            findItems(loot.lootList).filter(item -> m_matcher.isOld(item.item)).forEach(this::replace);
            if (m_converted > before)
            {
                m_changed.add(loot);
            }
        }
        return new LootConversion(m_converted, List.copyOf(m_changed), List.copyOf(m_unknown));
    }

    private static Stream<Item> findItems(Collection<Loot> _loots)
    {
        return _loots.stream().flatMap(loot -> switch (loot)
        {
            case Item item -> Stream.of(item);
            case LootCollection collection -> findItems(collection.getLootList());
            default -> Stream.empty();
        });
    }

    private void replace(Item _item)
    {
        Optional<ItemStack> match = m_matcher.match(_item.item);
        if (match.isEmpty())
        {
            m_unknown.add(ItemMatcher.nameOf(_item.item));
            return;
        }
        _item.item = match.get();
        m_converted++;
    }
}
