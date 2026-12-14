package fr.byxis.fireland.items.loot;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import org.bukkit.inventory.ItemStack;

/**
 * Replace the items of the loots that were made before the catalog, because the game only recognizes the items of the
 * catalog.
 */
public class LootConverter
{
    private final ItemMatcher m_matcher;

    /**
     * Create the converter.
     *
     * @param _matcher finds the new items
     */
    public LootConverter(ItemMatcher _matcher)
    {
        this.m_matcher = _matcher;
    }

    /**
     * Replace the old items and save the tables that changed. The other ones are never written.
     *
     * @param _tables the tables to convert
     * @return what changed and what must be checked by hand
     */
    public LootConversion convert(Collection<? extends LootTable> _tables)
    {
        int converted = 0;
        int changed = 0;
        Set<String> unknown = new TreeSet<>();
        for (LootTable table : _tables)
        {
            int replaced = convert(table, unknown);
            if (replaced > 0)
            {
                table.save();
                converted += replaced;
                changed++;
            }
        }
        return new LootConversion(converted, changed, List.copyOf(unknown));
    }

    private int convert(LootTable _table, Set<String> _unknown)
    {
        int replaced = 0;
        for (LootSlot slot : _table.slots().filter(slot -> m_matcher.isOld(slot.item())).toList())
        {
            Optional<ItemStack> match = m_matcher.match(slot.item());
            if (match.isPresent())
            {
                slot.replace(match.get());
                replaced++;
            }
            else
            {
                _unknown.add(ItemMatcher.nameOf(slot.item()));
            }
        }
        return replaced;
    }
}
