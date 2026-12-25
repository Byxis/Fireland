package fr.byxis.fireland.hub.moderation.sheet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class ItemTransferTest
{
    private static final int HELMET = 39;

    private MemoryItems m_from;
    private MemoryItems m_to;

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
        m_from = new MemoryItems();
        m_to = new MemoryItems();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private static ItemStack diamonds(int _amount)
    {
        return ItemStack.of(Material.DIAMOND, _amount);
    }

    @Test
    void movesAWholeStack()
    {
        m_from.set(5, diamonds(10));

        assertEquals(10, ItemTransfer.move(m_from, 5, 10, m_to));

        assertTrue(m_from.at(5).isEmpty());
        assertEquals(diamonds(10), m_to.at(0));
    }

    @Test
    void movesOnlyOne()
    {
        m_from.set(5, diamonds(10));

        assertEquals(1, ItemTransfer.move(m_from, 5, 1, m_to));

        assertEquals(diamonds(9), m_from.at(5));
        assertEquals(diamonds(1), m_to.at(0));
    }

    @Test
    void completesTheStacksBeforeTheEmptySlots()
    {
        m_from.set(5, diamonds(10));
        m_to.set(20, diamonds(60));

        ItemTransfer.move(m_from, 5, 10, m_to);

        assertEquals(diamonds(64), m_to.at(20));
        assertEquals(diamonds(6), m_to.at(0));
    }

    @Test
    void movesOnlyThePartThatFits()
    {
        m_from.set(5, diamonds(10));
        m_to.fill(ItemStack.of(Material.DIRT, 64));
        m_to.set(3, diamonds(60));

        assertEquals(4, ItemTransfer.move(m_from, 5, 10, m_to));

        assertEquals(diamonds(6), m_from.at(5));
        assertEquals(diamonds(64), m_to.at(3));
    }

    @Test
    void movesNothingIntoAFullInventory()
    {
        m_from.set(5, diamonds(10));
        m_to.fill(ItemStack.of(Material.DIRT, 64));

        assertEquals(0, ItemTransfer.move(m_from, 5, 10, m_to));

        assertEquals(10, m_from.count());
    }

    @Test
    void neverWearsNorStacksAnArmor()
    {
        ItemStack helmet = ItemStack.of(Material.IRON_HELMET);
        m_from.set(HELMET, helmet);
        m_to.set(0, helmet);

        ItemTransfer.move(m_from, HELMET, 1, m_to);

        assertEquals(helmet, m_to.at(1));
        assertTrue(m_to.at(HELMET).isEmpty());
        assertTrue(m_from.at(HELMET).isEmpty());
    }

    @Test
    void neverReplacesAnUnreadableItem()
    {
        m_from.set(5, diamonds(10));
        m_to.hide(0);

        ItemTransfer.move(m_from, 5, 10, m_to);

        assertTrue(m_to.at(0).isEmpty());
        assertEquals(diamonds(10), m_to.at(1));
    }
}
