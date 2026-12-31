package fr.byxis.fireland.trade.workshop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.trade.NamedItems;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class WeaponRepairsTest
{
    private PlayerMock m_anna;
    private NamedItems m_items;
    private int m_repairs;
    private boolean m_isAvailable = true;

    @BeforeEach
    void setUp()
    {
        m_anna = MockBukkit.mock().addPlayer("Anna");
        m_items = new NamedItems(Set.of("ak74", "machete", "scrap"));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private WeaponRepairs repairs()
    {
        ItemCatalog catalog = new ItemCatalog(Map.of("ak74", ItemCategory.FIREARM, "machete", ItemCategory.MELEE, "scrap",
                ItemCategory.MATERIAL), List.of(m_items));
        return new WeaponRepairs(catalog, player ->
        {
            if (m_isAvailable)
            {
                m_repairs++;
                player.getInventory().setItem(0, item("ak74", 1));
            }
            return m_isAvailable;
        });
    }

    private ItemStack item(String _id, int _amount)
    {
        return m_items.create(_id).orElseThrow().asQuantity(_amount);
    }

    private int count(String _id)
    {
        return Arrays.stream(m_anna.getInventory().getStorageContents())
                .filter(item -> item != null && m_items.identify(item).equals(Optional.of(_id)))
                .mapToInt(ItemStack::getAmount)
                .sum();
    }

    @Test
    void repairsTheWeaponsForTheScraps()
    {
        m_anna.getInventory().addItem(item("machete", 1), item("scrap", 40));

        assertEquals(RepairResult.REPAIRED, repairs().repair(m_anna));

        assertEquals(1, m_repairs);
        assertEquals(8, count("scrap"));
    }

    @Test
    void keepsWhatTheRepairChangedInTheInventory()
    {
        m_anna.getInventory().addItem(item("machete", 1), item("scrap", 32));

        repairs().repair(m_anna);

        assertEquals(1, count("ak74"));
        assertEquals(0, count("scrap"));
    }

    @Test
    void asksForNothingWithoutAWeapon()
    {
        m_anna.getInventory().addItem(item("scrap", 40));

        assertEquals(RepairResult.NO_WEAPON, repairs().repair(m_anna));

        assertEquals(0, m_repairs);
        assertEquals(40, count("scrap"));
    }

    @Test
    void refusesWithoutEnoughScraps()
    {
        m_anna.getInventory().addItem(item("ak74", 1), item("scrap", 31));

        assertEquals(RepairResult.MISSING_SCRAP, repairs().repair(m_anna));

        assertEquals(0, m_repairs);
        assertEquals(31, count("scrap"));
    }

    @Test
    void keepsTheScrapsWhenTheWeaponsCannotBeRepaired()
    {
        m_isAvailable = false;
        m_anna.getInventory().addItem(item("ak74", 1), item("scrap", 32));

        assertEquals(RepairResult.UNAVAILABLE, repairs().repair(m_anna));

        assertEquals(32, count("scrap"));
    }
}
