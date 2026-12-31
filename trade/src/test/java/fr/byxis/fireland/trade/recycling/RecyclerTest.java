package fr.byxis.fireland.trade.recycling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.event.RecordingEventPublisher;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.trade.NamedItems;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class RecyclerTest
{
    private PlayerMock m_anna;
    private NamedItems m_items;
    private RecordingEventPublisher m_events;
    private Recycler m_recycler;

    @BeforeEach
    void setUp()
    {
        m_anna = MockBukkit.mock().addPlayer("Anna");
        m_items = new NamedItems(Set.of("ak47", "scope", "bread", "scrap", "gunpowder"));
        m_events = new RecordingEventPublisher();
        ItemCatalog catalog = new ItemCatalog(Map.of("ak47", ItemCategory.FIREARM, "scope", ItemCategory.ATTACHMENT,
                "bread", ItemCategory.FOOD, "scrap", ItemCategory.MATERIAL, "gunpowder", ItemCategory.MATERIAL),
                List.of(m_items));
        RecyclingRules rules = new RecyclingRules(Map.of(ItemCategory.FIREARM, List.of(new Yield("scrap", 4, 4)),
                ItemCategory.ATTACHMENT, List.of(new Yield("scrap", 1, 1), new Yield("gunpowder", 2, 2))), Map.of(), Map.of());
        m_recycler = new Recycler(rules, catalog, new Random(1), m_events);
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

    private int count(String _id)
    {
        return Arrays.stream(m_anna.getInventory().getStorageContents())
                .filter(item -> item != null && m_items.identify(item).equals(Optional.of(_id)))
                .mapToInt(ItemStack::getAmount)
                .sum();
    }

    @Test
    void givesTheMaterialsOfEachItemAndKeepsTheOthers()
    {
        assertTrue(m_recycler.recycle(m_anna, List.of(item("ak47", 1), item("scope", 3), item("bread", 2))));

        assertEquals(7, count("scrap"));
        assertEquals(6, count("gunpowder"));
        assertEquals(2, count("bread"));
        ItemRecycledEvent event = (ItemRecycledEvent) m_events.events().getFirst();
        assertEquals(Map.of("ak47", 1, "scope", 3), event.getItems());
        assertEquals(Map.of("scrap", 7, "gunpowder", 6), event.getMaterials());
    }

    @Test
    void asksAConfirmationForAWeapon()
    {
        assertTrue(m_recycler.needsConfirmation(List.of(item("scope", 1), item("ak47", 1))));
        assertFalse(m_recycler.needsConfirmation(List.of(item("scope", 1), item("bread", 1))));
    }

    @Test
    void refusesWithoutSpaceBeforeDestroyingAnything()
    {
        for (int slot = 0; slot < 36; slot++)
        {
            m_anna.getInventory().setItem(slot, new ItemStack(Material.STONE, 64));
        }

        assertFalse(m_recycler.recycle(m_anna, List.of(item("ak47", 1))));

        assertTrue(m_events.events().isEmpty());
    }
}
