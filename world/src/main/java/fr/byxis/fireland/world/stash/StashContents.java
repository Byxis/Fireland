package fr.byxis.fireland.world.stash;

import fr.byxis.fireland.items.ItemCatalog;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.random.RandomGenerator;
import org.bukkit.inventory.ItemStack;

/**
 * Draws what a stash hides. A find with an item that cannot be created is ignored, and the others take its chances.
 */
public class StashContents
{
    private final List<Find> m_finds;
    private final ItemCatalog m_items;
    private final RandomGenerator m_random;

    /**
     * Create the draw.
     *
     * @param _finds  what the stashes can hide
     * @param _items  creates the items
     * @param _random makes the draw
     */
    public StashContents(List<Find> _finds, ItemCatalog _items, RandomGenerator _random)
    {
        this.m_finds = List.copyOf(_finds);
        this.m_items = _items;
        this.m_random = _random;
    }

    /**
     * Draw the content of one stash.
     *
     * @return the content, or empty if no item can be created
     */
    public Optional<Content> draw()
    {
        List<Find> finds = m_finds.stream().filter(find -> itemsOf(find).size() == find.items().size()).toList();
        if (finds.isEmpty())
        {
            return Optional.empty();
        }
        int ticket = m_random.nextInt(finds.stream().mapToInt(Find::chance).sum());
        Find drawn = finds.getFirst();
        for (Find find : finds)
        {
            drawn = find;
            ticket -= find.chance();
            if (ticket < 0)
            {
                break;
            }
        }
        return Optional.of(new Content(drawn.name(), itemsOf(drawn)));
    }

    private List<ItemStack> itemsOf(Find _find)
    {
        List<ItemStack> items = new ArrayList<>();
        for (Map.Entry<String, Integer> item : _find.items().entrySet())
        {
            m_items.create(item.getKey(), item.getValue()).ifPresent(items::add);
        }
        return items;
    }

    /**
     * What a stash hides.
     *
     * @param find  the name of the find
     * @param items the items to drop
     */
    public record Content(String find, List<ItemStack> items)
    {
        /**
         * Copy the items.
         */
        public Content
        {
            items = List.copyOf(items);
        }
    }
}
