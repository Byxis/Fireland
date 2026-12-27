package fr.byxis.fireland.trade.recycling;

import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.items.ItemGiver;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.random.RandomGenerator;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * Turn items into materials. Nothing is destroyed when the inventory cannot hold the materials and the items that are
 * kept.
 */
public class Recycler
{
    private static final Map<String, EquipmentSlot> ARMOR_SLOTS = Map.of("_HELMET", EquipmentSlot.HEAD,
            "_CHESTPLATE", EquipmentSlot.CHEST, "_LEGGINGS", EquipmentSlot.LEGS, "_BOOTS", EquipmentSlot.FEET);

    private final RecyclingRules m_rules;
    private final ItemCatalog m_catalog;
    private final RandomGenerator m_random;
    private final EventPublisher m_events;

    /**
     * Create the recycler.
     *
     * @param _rules   what each item gives
     * @param _catalog the catalog that recognizes the items and creates the materials
     * @param _random  the source of the draws
     * @param _events  where the recycling is announced
     */
    public Recycler(RecyclingRules _rules, ItemCatalog _catalog, RandomGenerator _random, EventPublisher _events)
    {
        this.m_rules = _rules;
        this.m_catalog = _catalog;
        this.m_random = _random;
        this.m_events = _events;
    }

    /**
     * Tell if the player must confirm, because a weapon is among the items.
     *
     * @param _items the items put in the recycler
     * @return whether a confirmation is needed
     */
    public boolean needsConfirmation(List<ItemStack> _items)
    {
        return _items.stream()
                .map(m_catalog::identify)
                .flatMap(Optional::stream)
                .anyMatch(id -> m_catalog.categoryOf(id) == ItemCategory.FIREARM);
    }

    /**
     * Recycle items. The materials and the items that give nothing go to the inventory of the player.
     *
     * @param _player the player
     * @param _items  the items put in the recycler
     * @return whether it was done, false if the inventory has no space, and then nothing changed
     */
    public boolean recycle(Player _player, List<ItemStack> _items)
    {
        Map<String, Integer> destroyed = new HashMap<>();
        Map<String, Integer> materials = new HashMap<>();
        List<ItemStack> given = new ArrayList<>();
        for (ItemStack item : _items)
        {
            List<Yield> yields = yieldsOf(item);
            if (yields.isEmpty())
            {
                given.add(item);
                continue;
            }
            destroyed.merge(m_catalog.identify(item).orElseThrow(), item.getAmount(), Integer::sum);
            yields.forEach(yield -> materials.merge(yield.material(), yield.draw(item.getAmount(), m_random), Integer::sum));
        }
        materials.values().removeIf(amount -> amount == 0);
        materials.forEach((material, amount) -> m_catalog.create(material, amount).ifPresent(given::add));
        if (!ItemGiver.give(_player.getInventory(), given))
        {
            return false;
        }
        if (!destroyed.isEmpty())
        {
            m_events.publish(new ItemRecycledEvent(_player, destroyed, materials));
        }
        return true;
    }

    private static EquipmentSlot slotOf(Material _material)
    {
        String name = _material.name();
        return ARMOR_SLOTS.entrySet().stream()
                .filter(slot -> name.endsWith(slot.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(EquipmentSlot.HAND);
    }

    private List<Yield> yieldsOf(ItemStack _item)
    {
        return m_catalog.identify(_item)
                .map(id -> m_rules.yieldsOf(id, m_catalog.categoryOf(id), slotOf(_item.getType())))
                .orElse(List.of());
    }
}
