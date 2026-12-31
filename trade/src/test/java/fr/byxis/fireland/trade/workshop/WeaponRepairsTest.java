package fr.byxis.fireland.trade.workshop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.trade.NamedItems;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class WeaponRepairsTest
{
    private static final int MAX_DAMAGE = 100;

    private PlayerMock m_anna;
    private NamedItems m_items;
    private WeaponRepairs m_repairs;

    @BeforeEach
    void setUp()
    {
        m_anna = MockBukkit.mock().addPlayer("Anna");
        m_items = new NamedItems(Set.of("ak74", "m4a4", "machete", "scrap"));
        ItemCatalog catalog = new ItemCatalog(Map.of("ak74", ItemCategory.FIREARM, "m4a4", ItemCategory.FIREARM, "machete",
                ItemCategory.MELEE, "scrap", ItemCategory.MATERIAL), List.of(m_items));
        Recipe ak74 = new Recipe("ak74", "plan_ak74", new RecipeCategory("C", 10, Duration.ofMinutes(20), 60),
                Map.of("scrap", 140), Duration.ofMinutes(20));
        m_repairs = new WeaponRepairs(catalog, Map.of("ak74", ak74));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private ItemStack item(String _id, int _amount)
    {
        return m_items.create(_id).orElseThrow().asQuantity(_amount);
    }

    private ItemStack worn(String _id, int _damage)
    {
        ItemStack weapon = item(_id, 1).withType(Material.IRON_SWORD);
        weapon.editMeta(Damageable.class, meta ->
        {
            meta.setMaxDamage(MAX_DAMAGE);
            meta.setDamage(_damage);
        });
        return weapon;
    }

    private int damageOf(int _slot)
    {
        return ((Damageable) m_anna.getInventory().getItem(_slot).getItemMeta()).getDamage();
    }

    private int scraps()
    {
        return Arrays.stream(m_anna.getInventory().getStorageContents())
                .filter(item -> item != null && m_items.identify(item).equals(Optional.of("scrap")))
                .mapToInt(ItemStack::getAmount)
                .sum();
    }

    @Test
    void pricesEachWornWeaponByItsWearAndItsCraft()
    {
        m_anna.getInventory().setItem(0, worn("ak74", 50));
        m_anna.getInventory().setItem(1, worn("m4a4", 100));
        m_anna.getInventory().setItem(2, worn("machete", 50));
        m_anna.getInventory().setItem(3, item("ak74", 1));

        List<WornWeapon> weapons = m_repairs.wornWeapons(m_anna);

        assertEquals(List.of(18, 38, 5), weapons.stream().map(WornWeapon::price).toList());
        assertEquals(List.of(50, 100, 50), weapons.stream().map(WornWeapon::wear).toList());
    }

    @Test
    void repairsOnlyTheChosenWeapon()
    {
        m_anna.getInventory().setItem(0, worn("ak74", 50));
        m_anna.getInventory().setItem(1, worn("machete", 50));
        m_anna.getInventory().setItem(2, item("scrap", 40));

        assertEquals(RepairResult.REPAIRED, m_repairs.repair(m_anna, m_repairs.wornWeapons(m_anna).getFirst()));

        assertEquals(0, damageOf(0));
        assertEquals(50, damageOf(1));
        assertEquals(22, scraps());
    }

    @Test
    void repairsAWeaponHeldInTheOtherHand()
    {
        m_anna.getInventory().setItemInOffHand(worn("machete", 100));
        m_anna.getInventory().setItem(0, item("scrap", 10));

        assertEquals(RepairResult.REPAIRED, m_repairs.repair(m_anna, m_repairs.wornWeapons(m_anna).getFirst()));

        assertEquals(List.of(), m_repairs.wornWeapons(m_anna));
        assertEquals(0, scraps());
    }

    @Test
    void refusesWithoutEnoughScraps()
    {
        m_anna.getInventory().setItem(0, worn("ak74", 50));
        m_anna.getInventory().setItem(1, item("scrap", 17));

        assertEquals(RepairResult.MISSING_SCRAP, m_repairs.repair(m_anna, m_repairs.wornWeapons(m_anna).getFirst()));

        assertEquals(50, damageOf(0));
        assertEquals(17, scraps());
    }

    @Test
    void takesNothingWhenTheWeaponMoved()
    {
        m_anna.getInventory().setItem(0, worn("ak74", 50));
        m_anna.getInventory().setItem(1, item("scrap", 40));
        WornWeapon weapon = m_repairs.wornWeapons(m_anna).getFirst();
        m_anna.getInventory().setItem(0, worn("ak74", 90));

        assertEquals(RepairResult.CHANGED, m_repairs.repair(m_anna, weapon));

        assertEquals(90, damageOf(0));
        assertEquals(40, scraps());
    }
}
