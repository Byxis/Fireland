package fr.byxis.fireland.core.item;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class ItemGiverTest
{
    private static final int SLOTS = 36;

    private PlayerInventory m_inventory;

    @BeforeEach
    void setUp()
    {
        m_inventory = MockBukkit.mock().addPlayer().getInventory();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void fill(int _slots)
    {
        for (int i = 0; i < _slots; i++)
        {
            m_inventory.setItem(i, ItemStack.of(Material.STONE, 64));
        }
    }

    private int count(Material _material)
    {
        return m_inventory.all(_material).values().stream().mapToInt(ItemStack::getAmount).sum();
    }

    @Test
    void givesTheItems()
    {
        assertTrue(ItemGiver.give(m_inventory, List.of(ItemStack.of(Material.PAPER, 3), ItemStack.of(Material.STICK))));
        assertEquals(3, count(Material.PAPER));
        assertEquals(1, count(Material.STICK));
    }

    @Test
    void refusesWhenTheInventoryIsFull()
    {
        fill(SLOTS);

        assertFalse(ItemGiver.give(m_inventory, List.of(ItemStack.of(Material.PAPER))));
        assertEquals(0, count(Material.PAPER));
    }

    @Test
    void fillsAStackThatIsNotComplete()
    {
        fill(SLOTS - 1);
        m_inventory.setItem(SLOTS - 1, ItemStack.of(Material.PAPER, 60));

        assertFalse(ItemGiver.hasSpace(m_inventory, List.of(ItemStack.of(Material.PAPER, 5))));
        assertTrue(ItemGiver.give(m_inventory, List.of(ItemStack.of(Material.PAPER, 4))));
        assertEquals(64, count(Material.PAPER));
    }

    @Test
    void givesNothingWhenOnlyAPartFits()
    {
        fill(SLOTS - 1);
        ItemStack[] before = m_inventory.getContents();

        assertFalse(ItemGiver.give(m_inventory, List.of(ItemStack.of(Material.PAPER), ItemStack.of(Material.STICK))));
        assertArrayEquals(before, m_inventory.getContents());
    }

    @Test
    void splitsALargeAmountByTheStackOfTheItem()
    {
        ItemStack syringes = ItemStack.of(Material.WHEAT_SEEDS);
        syringes.editMeta(meta -> meta.setMaxStackSize(4));
        fill(SLOTS - 2);

        assertFalse(ItemGiver.hasSpace(m_inventory, List.of(syringes.asQuantity(9))));
        assertTrue(ItemGiver.give(m_inventory, List.of(syringes.asQuantity(8))));
        assertEquals(8, count(Material.WHEAT_SEEDS));
        assertEquals(2, m_inventory.all(Material.WHEAT_SEEDS).size());
    }

    @Test
    void doesNotUseTheSlotsOfTheArmor()
    {
        fill(SLOTS);

        assertFalse(ItemGiver.hasSpace(m_inventory, List.of(ItemStack.of(Material.IRON_HELMET))));
    }

    @Test
    void doesNotChangeTheGivenItems()
    {
        ItemStack paper = ItemStack.of(Material.PAPER, 100);

        ItemGiver.give(m_inventory, List.of(paper));

        assertEquals(100, paper.getAmount());
    }
}
