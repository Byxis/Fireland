package fr.byxis.fireland.trade.workshop;

import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.trade.InventoryItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;

/**
 * Repair the weapons of a player one by one, for scraps.
 */
public class WeaponRepairs
{
    private static final String SCRAP = "scrap";
    private static final int PERCENT = 100;
    private static final int FIREARM_SCRAPS = 150;
    private static final int MELEE_SCRAPS = 40;

    private final ItemCatalog m_catalog;
    private final InventoryItems m_items;
    private final Map<String, Recipe> m_recipes;

    /**
     * Create the repairs.
     *
     * @param _catalog the catalog that recognizes the weapons and the scraps
     * @param _recipes the recipes, by item, which give what a weapon costs to make
     */
    public WeaponRepairs(ItemCatalog _catalog, Map<String, Recipe> _recipes)
    {
        this.m_catalog = _catalog;
        this.m_items = new InventoryItems(_catalog);
        this.m_recipes = Map.copyOf(_recipes);
    }

    /**
     * Get the worn weapons of a player, wherever they are in the inventory.
     *
     * @param _player the player
     * @return the weapons to repair, in the order of the slots
     */
    public List<WornWeapon> wornWeapons(Player _player)
    {
        ItemStack[] contents = _player.getInventory().getContents();
        List<WornWeapon> weapons = new ArrayList<>();
        for (int slot = 0; slot < contents.length; slot++)
        {
            if (contents[slot] != null)
            {
                wornWeapon(slot, contents[slot]).ifPresent(weapons::add);
            }
        }
        return weapons;
    }

    /**
     * Repair one weapon. Nothing happens if the weapon moved or wore out further since it was shown.
     *
     * @param _player the player
     * @param _weapon the weapon as it was shown
     * @return {@link RepairResult#REPAIRED}, or why nothing happened
     */
    public RepairResult repair(Player _player, WornWeapon _weapon)
    {
        PlayerInventory inventory = _player.getInventory();
        ItemStack current = inventory.getItem(_weapon.slot());
        if (current == null || !current.equals(_weapon.item()))
        {
            return RepairResult.CHANGED;
        }
        ItemStack[] storage = inventory.getStorageContents();
        if (m_items.count(storage, SCRAP) < _weapon.price())
        {
            return RepairResult.MISSING_SCRAP;
        }
        m_items.take(storage, SCRAP, _weapon.price());
        inventory.setStorageContents(storage);
        ItemStack repaired = current.clone();
        repaired.editMeta(Damageable.class, meta -> meta.setDamage(0));
        inventory.setItem(_weapon.slot(), repaired);
        return RepairResult.REPAIRED;
    }

    private Optional<WornWeapon> wornWeapon(int _slot, ItemStack _item)
    {
        if (!(_item.getItemMeta() instanceof Damageable meta) || !meta.hasDamage())
        {
            return Optional.empty();
        }
        int maxDamage = meta.hasMaxDamage() ? meta.getMaxDamage() : _item.getType().getMaxDurability();
        if (maxDamage < 1)
        {
            return Optional.empty();
        }
        return m_catalog.identify(_item).flatMap(id -> craftScraps(id).map(scraps -> new WornWeapon(_slot, _item.clone(),
                Math.min(PERCENT, Math.ceilDiv(meta.getDamage() * PERCENT, maxDamage)),
                RepairPrice.of(scraps, meta.getDamage(), maxDamage))));
    }

    private Optional<Integer> craftScraps(String _id)
    {
        int reference;
        ItemCategory category = m_catalog.categoryOf(_id);
        if (category == ItemCategory.FIREARM)
        {
            reference = FIREARM_SCRAPS;
        }
        else if (category == ItemCategory.MELEE)
        {
            reference = MELEE_SCRAPS;
        }
        else
        {
            return Optional.empty();
        }
        Recipe recipe = m_recipes.get(_id);
        return Optional.of(recipe == null ? reference : recipe.materials().getOrDefault(SCRAP, reference));
    }
}
