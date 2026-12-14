package fr.byxis.fireland.items.loot;

import com.codisimus.plugins.phatloots.PhatLoot;
import com.codisimus.plugins.phatloots.loot.Item;
import com.codisimus.plugins.phatloots.loot.Loot;
import com.codisimus.plugins.phatloots.loot.LootCollection;
import java.util.Collection;
import java.util.stream.Stream;
import org.bukkit.inventory.ItemStack;

/**
 * A table of PhatLoots. This class needs that plugin.
 *
 * @param loot the table
 */
record PhatLootTable(PhatLoot loot) implements LootTable
{
    @Override
    public Stream<LootSlot> slots()
    {
        return findSlots(loot.lootList);
    }

    @Override
    public void save()
    {
        loot.save();
    }

    private static Stream<LootSlot> findSlots(Collection<Loot> _loots)
    {
        return _loots.stream().flatMap(loot -> switch (loot)
        {
            case Item item -> Stream.of(new Slot(item));
            case LootCollection collection -> findSlots(collection.getLootList());
            default -> Stream.empty();
        });
    }

    private record Slot(Item loot) implements LootSlot
    {
        @Override
        public ItemStack item()
        {
            return loot.item;
        }

        @Override
        public void replace(ItemStack _item)
        {
            loot.item = _item;
        }
    }
}
