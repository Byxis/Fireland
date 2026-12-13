package fr.byxis.fireland.core.item;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import org.bukkit.inventory.ItemStack;

/**
 * Every item of the game, by its identifier.
 */
public class ItemCatalog
{
    private final Map<String, ItemCategory> m_categories;
    private final List<ItemProvider> m_providers;

    /**
     * Create the catalog.
     *
     * @param _categories the category of each item
     * @param _providers  the sources of the items
     */
    public ItemCatalog(Map<String, ItemCategory> _categories, List<ItemProvider> _providers)
    {
        this.m_categories = new TreeMap<>(_categories);
        this.m_providers = List.copyOf(_providers);
    }

    /**
     * Check that an identifier exists, for example the one of an article in a file.
     *
     * @param _id the identifier
     * @return whether the catalog has this item
     */
    public boolean contains(String _id)
    {
        return m_categories.containsKey(_id);
    }

    /**
     * Get the identifier of every item.
     *
     * @return the identifiers, in alphabetical order
     */
    public Set<String> ids()
    {
        return Collections.unmodifiableSet(m_categories.keySet());
    }

    /**
     * Get the category of an item.
     *
     * @param _id the identifier
     * @return the category
     * @throws IllegalArgumentException if the catalog does not have this item
     */
    public ItemCategory categoryOf(String _id)
    {
        requireKnown(_id);
        return m_categories.get(_id);
    }

    /**
     * Create an item. Do it before the payment, because an item of WeaponMechanics is missing when that plugin is.
     *
     * @param _id     the identifier
     * @param _amount how many, which can be more than one stack
     * @return the item, or nothing if its source cannot create it
     * @throws IllegalArgumentException if the catalog does not have this item, or if the amount is not positive
     */
    public Optional<ItemStack> create(String _id, int _amount)
    {
        requireKnown(_id);
        if (_amount <= 0)
        {
            throw new IllegalArgumentException("Cannot create " + _amount + " " + _id);
        }
        Optional<ItemStack> created = m_providers.stream()
                .flatMap(provider -> provider.create(_id).stream())
                .findFirst();
        created.ifPresent(item -> item.setAmount(_amount));
        return created;
    }

    /**
     * Recognize an item.
     *
     * @param _item the item, or null for an empty slot
     * @return its identifier, or nothing if it is an ordinary object
     */
    public Optional<String> identify(ItemStack _item)
    {
        if (_item == null || _item.isEmpty())
        {
            return Optional.empty();
        }
        return m_providers.stream()
                .flatMap(provider -> provider.identify(_item).stream())
                .findFirst();
    }

    /**
     * Find the items that cannot be created and then recognized, because their source is missing or does not know them.
     *
     * @return their identifiers, in alphabetical order
     */
    public List<String> findBroken()
    {
        return m_categories.keySet().stream().filter(id -> !create(id, 1).flatMap(this::identify).equals(Optional.of(id))).toList();
    }

    private void requireKnown(String _id)
    {
        if (!contains(_id))
        {
            throw new IllegalArgumentException("The catalog does not have the item " + _id);
        }
    }
}
