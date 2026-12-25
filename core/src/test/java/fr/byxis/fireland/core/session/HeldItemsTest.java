package fr.byxis.fireland.core.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.inventory.AnvilInventoryMock;
import org.mockbukkit.mockbukkit.inventory.EnchantingInventoryMock;

class HeldItemsTest
{
    private final HeldItems m_items = new HeldItems();
    private final HeldItemsListener m_listener = new HeldItemsListener(m_items);
    private ServerMock m_server;
    private PlayerMock m_player;
    private ItemStack m_diamonds;
    private ItemStack m_emeralds;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_player = enter("Anna");
        m_diamonds = ItemStack.of(Material.DIAMOND, 4);
        m_emeralds = ItemStack.of(Material.EMERALD, 2);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private PlayerMock enter(String _name)
    {
        PlayerMock player = m_server.addPlayer(_name);
        player.openInventory(m_server.createInventory(null, 9));
        return player;
    }

    private void crashAfterASave()
    {
        PersistentDataContainer file = m_server.addSimpleWorld("file").getPersistentDataContainer();
        m_items.saveWith(() -> m_player.getPersistentDataContainer().copyTo(file, true));
        m_player = enter("Saved");
        file.copyTo(m_player.getPersistentDataContainer(), true);
    }

    private void join()
    {
        m_listener.onJoin(new PlayerJoinEvent(m_player, Component.empty()));
    }

    private void quit()
    {
        m_listener.onQuit(new PlayerQuitEvent(m_player, Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));
    }

    private Inventory open(Inventory _station, ItemStack... _items)
    {
        for (int slot = 0; slot < _items.length; slot++)
        {
            _station.setItem(slot, _items[slot]);
        }
        m_player.openInventory(_station);
        return _station;
    }

    private List<ItemStack> bag()
    {
        return Stream.of(m_player.getInventory().getStorageContents()).filter(item -> item != null && !item.isEmpty()).toList();
    }

    private List<Item> ground()
    {
        return List.copyOf(m_player.getWorld().getEntitiesByClass(Item.class));
    }

    @Test
    void savesTheCursorWithoutTouchingIt()
    {
        m_player.setItemOnCursor(m_diamonds);

        m_items.saveWith(() -> assertEquals(1, m_player.getPersistentDataContainer().getKeys().size()));

        assertEquals(m_diamonds, m_player.getItemOnCursor());
        assertEquals(List.of(), bag());
        assertTrue(m_player.getPersistentDataContainer().isEmpty());
    }

    @Test
    void givesTheCursorBackAfterACrash()
    {
        m_player.setItemOnCursor(m_diamonds);
        crashAfterASave();
        join();
        assertEquals(List.of(m_diamonds), bag());

        join();
        assertEquals(List.of(m_diamonds), bag());
    }

    @Test
    void savesNothingForEmptyHands()
    {
        m_items.saveWith(() -> assertTrue(m_player.getPersistentDataContainer().isEmpty()));
    }

    @Test
    void forgetsTheSavedItemsWhenTheSaveFails()
    {
        m_player.setItemOnCursor(m_diamonds);

        assertThrows(IllegalStateException.class, () -> m_items.saveWith(() ->
        {
            throw new IllegalStateException("The disk is full");
        }));

        assertTrue(m_player.getPersistentDataContainer().isEmpty());
    }

    @Test
    void savesAWorkstationWithoutItsResult()
    {
        open(new AnvilInventoryMock(m_player), m_diamonds, m_emeralds, ItemStack.of(Material.NETHER_STAR));
        crashAfterASave();
        join();

        assertEquals(List.of(m_diamonds, m_emeralds), bag());
    }

    @Test
    void savesEverySlotOfAWorkstationWithoutResult()
    {
        open(new EnchantingInventoryMock(m_player), m_diamonds, m_emeralds);
        crashAfterASave();
        join();

        assertEquals(List.of(m_diamonds, m_emeralds), bag());
    }

    @Test
    void leavesTheItemsOfAChestInTheChest()
    {
        open(m_server.createInventory(null, 27), m_diamonds);
        crashAfterASave();
        join();

        assertEquals(List.of(), bag());
    }

    @Test
    void keepsWhatAPlayerHoldsWhenTheyLeave()
    {
        Inventory anvil = open(new AnvilInventoryMock(m_player), m_emeralds);
        m_player.setItemOnCursor(m_diamonds);

        m_listener.onClose(new InventoryCloseEvent(m_player.getOpenInventory(), InventoryCloseEvent.Reason.DISCONNECT));
        assertTrue(m_player.getItemOnCursor().isEmpty());
        assertNull(anvil.getItem(0));
        quit();
        assertEquals(List.of(), ground());

        join();
        assertEquals(List.of(m_diamonds, m_emeralds), bag());
    }

    @Test
    void leavesANormalCloseToTheServer()
    {
        m_player.setItemOnCursor(m_diamonds);

        m_listener.onClose(new InventoryCloseEvent(m_player.getOpenInventory(), InventoryCloseEvent.Reason.PLAYER));

        assertEquals(m_diamonds, m_player.getItemOnCursor());
    }

    @Test
    void dropsWhatAPlayerHoldsWhenTheyDieByLeaving()
    {
        m_player.setHealth(0);
        open(m_server.createInventory(null, 9));
        m_player.setItemOnCursor(m_diamonds);

        quit();

        assertEquals(List.of(m_diamonds), ground().stream().map(Item::getItemStack).toList());
        assertTrue(m_player.getPersistentDataContainer().isEmpty());
    }
}
