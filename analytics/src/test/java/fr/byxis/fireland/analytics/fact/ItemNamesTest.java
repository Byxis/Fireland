package fr.byxis.fireland.analytics.fact;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class ItemNamesTest
{
    private final ItemNames m_names = new ItemNames(
            item -> item.getType() == Material.IRON_HOE ? Optional.of("ak47") : Optional.empty());

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void usesTheIdentifierOfTheCatalog()
    {
        assertEquals("ak47", m_names.name(ItemStack.of(Material.IRON_HOE)));
    }

    @Test
    void usesTheMaterialOfAnyOtherItem()
    {
        assertEquals("cooked_beef", m_names.name(ItemStack.of(Material.COOKED_BEEF)));
    }

    @Test
    void namesAnEmptyHand()
    {
        assertEquals(ItemNames.HAND, m_names.name(ItemStack.empty()));
        assertEquals(ItemNames.HAND, m_names.name(null));
    }
}
