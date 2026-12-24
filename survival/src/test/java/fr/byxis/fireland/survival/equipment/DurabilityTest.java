package fr.byxis.fireland.survival.equipment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class DurabilityTest
{
    private ItemStack m_item;

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
        m_item = ItemStack.of(Material.BROWN_DYE);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void aNewItemIsWhole()
    {
        assertEquals(Durability.FULL, Durability.of(m_item));
    }

    @Test
    void wearsOutUntilNothingRemains()
    {
        assertFalse(Durability.lower(m_item, 99.5));
        assertEquals(0.5, Durability.of(m_item));
        assertTrue(Durability.lower(m_item, 2));
        assertEquals(0, Durability.of(m_item));
    }

    @Test
    void replacesOnlyTheSecondLine()
    {
        m_item.lore(List.of(Component.text("first"), Component.text("second"), Component.text("third")));

        Durability.lower(m_item, 10);
        Durability.lower(m_item, 10);

        assertEquals(3, m_item.lore().size());
        assertEquals(Component.text("first"), m_item.lore().getFirst());
        assertEquals(Component.text("third"), m_item.lore().getLast());
    }
}
