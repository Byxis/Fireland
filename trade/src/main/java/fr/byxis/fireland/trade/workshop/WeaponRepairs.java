package fr.byxis.fireland.trade.workshop;

import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.trade.InventoryItems;
import java.util.Arrays;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/**
 * Repair every weapon that a player carries, for scraps.
 */
public class WeaponRepairs
{
    /** The scraps that one repair costs. */
    public static final int PRICE = 32;

    private static final String SCRAP = "scrap";
    private static final Set<ItemCategory> WEAPONS = Set.of(ItemCategory.FIREARM, ItemCategory.MELEE);

    private final ItemCatalog m_catalog;
    private final InventoryItems m_items;
    private final Predicate<Player> m_repair;

    /**
     * Create the repairs.
     *
     * @param _catalog the catalog that recognizes the weapons and the scraps
     * @param _repair  repairs the weapons of a player, and tells whether it could
     */
    public WeaponRepairs(ItemCatalog _catalog, Predicate<Player> _repair)
    {
        this.m_catalog = _catalog;
        this.m_items = new InventoryItems(_catalog);
        this.m_repair = _repair;
    }

    /**
     * Repair the weapons of a player. The scraps are taken only once the weapons are repaired.
     *
     * @param _player the player
     * @return {@link RepairResult#REPAIRED}, or why nothing happened
     */
    public RepairResult repair(Player _player)
    {
        PlayerInventory inventory = _player.getInventory();
        if (Arrays.stream(inventory.getContents()).filter(Objects::nonNull).noneMatch(this::isWeapon))
        {
            return RepairResult.NO_WEAPON;
        }
        if (m_items.count(inventory.getStorageContents(), SCRAP) < PRICE)
        {
            return RepairResult.MISSING_SCRAP;
        }
        if (!m_repair.test(_player))
        {
            return RepairResult.UNAVAILABLE;
        }
        ItemStack[] repaired = inventory.getStorageContents();
        m_items.take(repaired, SCRAP, PRICE);
        inventory.setStorageContents(repaired);
        return RepairResult.REPAIRED;
    }

    private boolean isWeapon(ItemStack _item)
    {
        return m_catalog.identify(_item).map(m_catalog::categoryOf).filter(WEAPONS::contains).isPresent();
    }
}
