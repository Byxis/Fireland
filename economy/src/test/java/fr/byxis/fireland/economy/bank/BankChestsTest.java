package fr.byxis.fireland.economy.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.economy.EconomyPermission;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.economy.task.Background;
import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BankChestsTest
{
    private static final int FIRST_CHEST = 13;

    private final Deque<Runnable> m_background = new ArrayDeque<>();
    private final Deque<Runnable> m_nextTick = new ArrayDeque<>();
    private EconomyServer m_server;
    private PlayerMock m_player;
    private Bank m_bank;
    private BankMenu m_menu;
    private BankItems m_items;
    private BankChests m_chests;
    private BankChestListener m_listener;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new EconomyServer();
        m_player = m_server.join("Anna");
        m_bank = new Bank(m_server.accounts(), m_server.wallet());
        m_items = new BankItems(new BankItemRepository(m_server.database().get()),
                new Background(m_background::add, Runnable::run, EconomyServer.logger()), EconomyServer.logger());
        m_chests = new BankChests(m_bank, m_items, m_server.messages());
        m_menu = new BankMenu(m_bank, m_chests, m_server.messages());
        m_listener = new BankChestListener(m_chests, m_menu,
                m_server.messages(), m_nextTick::add);
        m_server.get().getPluginManager().registerEvents(m_listener, m_server.plugin());
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void runBackground()
    {
        while (!m_background.isEmpty())
        {
            m_background.poll().run();
        }
    }

    private Inventory open(int _chest)
    {
        m_chests.open(m_player, _chest);
        runBackground();
        return m_player.getOpenInventory().getTopInventory();
    }

    private InventoryClickEvent click(int _rawSlot, InventoryAction _action)
    {
        InventoryClickEvent event = new InventoryClickEvent(m_player.getOpenInventory(),
                InventoryType.SlotType.CONTAINER, _rawSlot, ClickType.LEFT, _action);
        m_listener.onClick(event);
        return event;
    }

    @Test
    void storesEveryKindOfItem()
    {
        ItemStack named = ItemStack.of(Material.ARROW, 3);
        named.editMeta(meta -> meta.setCustomModelData(12));
        Inventory chest = open(0);
        assertEquals(9, chest.getSize());
        chest.setItem(0, ItemStack.of(Material.WHITE_STAINED_GLASS_PANE, 64));
        chest.setItem(8, named);
        m_player.closeInventory();
        runBackground();

        Inventory again = open(0);
        assertEquals(ItemStack.of(Material.WHITE_STAINED_GLASS_PANE, 64), again.getItem(0));
        assertEquals(named, again.getItem(8));
        again.clear();
        m_player.closeInventory();
        assertTrue(open(0).isEmpty());
    }

    @Test
    void separatesTheChests()
    {
        m_server.allow(m_player, EconomyPermission.BANK_BONUS_1);
        m_bank.replaceLevel(m_player, 6);
        open(0).setItem(53, ItemStack.of(Material.STONE));
        m_player.closeInventory();
        Inventory second = open(1);
        assertTrue(second.isEmpty());
        assertEquals(54, second.getSize());
        second.setItem(0, ItemStack.of(Material.DIRT));
        m_player.closeInventory();

        assertEquals(ItemStack.of(Material.STONE), open(0).getItem(53));
        assertEquals(ItemStack.of(Material.DIRT), open(1).getItem(0));
    }

    @Test
    void neverCopiesAnItemWhenTheChestOpensBeforeTheSave()
    {
        open(0).setItem(0, ItemStack.of(Material.DIAMOND));
        m_player.closeInventory();
        runBackground();

        open(0).clear();
        m_chests.open(m_player, 0);
        m_chests.open(m_player, 0);
        runBackground();
        assertTrue(m_player.getOpenInventory().getTopInventory().isEmpty());
        m_chests.saveAll();
        runBackground();
        assertEquals(0, m_items.countUnsaved());
    }

    @Test
    void keepsTheItemsWhileTheDatabaseIsDown() throws SQLException
    {
        open(0).setItem(0, ItemStack.of(Material.DIAMOND));
        m_server.database().hide("economy_bank_items");
        m_player.closeInventory();
        m_items.saveAll();
        runBackground();
        assertEquals(1, m_items.countUnsaved());
        m_chests.open(m_player, 0);
        runBackground();
        assertEquals(List.of("bank.unavailable"), EconomyServer.read(m_player));

        m_server.database().show("economy_bank_items");
        assertEquals(ItemStack.of(Material.DIAMOND), open(0).getItem(0));
        m_items.saveAll();
        runBackground();
        assertEquals(0, m_items.countUnsaved());
        assertEquals(1, new BankItemRepository(m_server.database().get()).load(m_player.getUniqueId()).size());
    }

    @Test
    void refusesToOpenWithAnUnreadableItem()
    {
        new BankItemRepository(m_server.database().get()).save(m_player.getUniqueId(), 0, Map.of(3, new byte[] {1}));
        m_chests.open(m_player, 0);
        runBackground();
        assertEquals(List.of("bank.unavailable"), EconomyServer.read(m_player));
    }

    @Test
    void letsThePlayerOnlyTakeFromTheLockedSlots()
    {
        m_bank.replaceLevel(m_player, 1);
        open(0).setItem(17, ItemStack.of(Material.STONE));
        m_player.closeInventory();
        m_bank.replaceLevel(m_player, 0);
        Inventory chest = open(0);
        assertEquals(18, chest.getSize());

        assertFalse(click(0, InventoryAction.PLACE_ALL).isCancelled());
        assertFalse(click(17, InventoryAction.PICKUP_ALL).isCancelled());
        assertFalse(click(17, InventoryAction.MOVE_TO_OTHER_INVENTORY).isCancelled());
        assertTrue(click(17, InventoryAction.SWAP_WITH_CURSOR).isCancelled());
        assertTrue(click(17, InventoryAction.HOTBAR_SWAP).isCancelled());
        assertTrue(click(9, InventoryAction.PLACE_ONE).isCancelled());
        assertTrue(click(20, InventoryAction.MOVE_TO_OTHER_INVENTORY).isCancelled());
        assertFalse(click(20, InventoryAction.PICKUP_ALL).isCancelled());
        assertTrue(drag(8, 9).isCancelled());
        assertFalse(drag(7, 8).isCancelled());
    }

    private InventoryDragEvent drag(int _first, int _second)
    {
        ItemStack stone = ItemStack.of(Material.STONE);
        InventoryDragEvent event = new InventoryDragEvent(m_player.getOpenInventory(), null, stone, false,
                Map.of(_first, stone, _second, stone));
        m_listener.onDrag(event);
        return event;
    }

    @Test
    void keepsALockedChestClosedWhenItIsEmpty()
    {
        m_chests.open(m_player, 1);
        runBackground();
        assertEquals(List.of("bank.chest.locked"), EconomyServer.read(m_player));
    }

    @Test
    void onlyAsksForTheLevelWhenTheRankIsEnough()
    {
        m_server.allow(m_player, EconomyPermission.BANK_BONUS_1);
        m_menu.open(m_player);
        assertEquals(List.of("bank.chest.name", "bank.chest.level"), EconomyServer.icon(m_player, FIRST_CHEST + 1));
        assertEquals(List.of("bank.chest.name", "bank.chest.rank", "bank.chest.level"),
                EconomyServer.icon(m_player, FIRST_CHEST + 2));
        m_bank.replaceLevel(m_player, 3);
        m_menu.open(m_player);
        assertEquals(List.of("bank.chest.name", "bank.chest.slots"), EconomyServer.icon(m_player, FIRST_CHEST + 1));
    }

    @Test
    void goesBackToTheMenuWhenThePlayerClosesAChest()
    {
        open(0);
        m_player.closeInventory(InventoryCloseEvent.Reason.PLAYER);
        m_nextTick.remove().run();
        assertTrue(EconomyServer.hasMenu(m_player));
        assertEquals(List.of("bank.chest.name", "bank.chest.slots"), EconomyServer.icon(m_player, FIRST_CHEST));
        assertEquals(List.of("bank.chest.name", "bank.chest.rank", "bank.chest.level"), EconomyServer.icon(m_player, FIRST_CHEST + 1));
    }

    private int countStored()
    {
        return new BankItemRepository(m_server.database().get()).load(m_player.getUniqueId()).size();
    }

    @Test
    void savesTheChestsWithTheWorldAndNotBefore()
    {
        open(0).setItem(0, ItemStack.of(Material.DIAMOND));
        m_player.closeInventory();
        runBackground();
        assertEquals(0, countStored());

        open(0).setItem(1, ItemStack.of(Material.DIAMOND));
        m_chests.saveAll();
        runBackground();
        assertEquals(2, countStored());
    }

    @Test
    void savesTheChestsOfAPlayerWhoLeaves()
    {
        open(0).setItem(0, ItemStack.of(Material.DIAMOND));
        m_player.closeInventory();
        m_chests.save(UUID.randomUUID());
        runBackground();
        assertEquals(0, countStored());
        m_chests.save(m_player.getUniqueId());
        runBackground();
        assertEquals(1, countStored());
    }

    @Test
    void savesTheOpenChestsWhenTheServerStops()
    {
        open(0).setItem(0, ItemStack.of(Material.DIAMOND));
        m_chests.closeAll();
        m_chests.saveAll();
        runBackground();
        assertEquals(1, new BankItemRepository(m_server.database().get()).load(m_player.getUniqueId()).size());
    }
}
