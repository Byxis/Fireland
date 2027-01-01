package fr.byxis.fireland.hub.moderation.sheet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.command.CommandRunner;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.world.WorldSaveEvent;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class SheetItemsTest
{
    private static final int THEIR_BAG = 0;
    private static final int THEIR_HOTBAR = 27;
    private static final int THEIR_CHESTPLATE = 37;
    private static final int MY_BAG = 54;
    private static final int MY_HOTBAR = 81;
    private static final int STORAGE_SIZE = 36;

    @TempDir
    private Path m_files;
    private SheetServer m_server;
    private PlayerMock m_anna;
    private PlayerMock m_ben;

    @BeforeEach
    void setUp()
    {
        m_server = new SheetServer(m_files);
        m_anna = m_server.join("Anna");
        m_ben = m_server.join("Ben");
        m_ben.getInventory().setItem(0, diamonds(5));
        m_server.sheets().open(m_anna, SheetServer.known(m_ben), click ->
        {
        });
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private static ItemStack diamonds(int _amount)
    {
        return ItemStack.of(Material.DIAMOND, _amount);
    }

    private void click(ClickType _type, int _slot)
    {
        click(_type, _slot, -1);
    }

    private void click(ClickType _type, int _slot, int _key)
    {
        InventoryClickEvent event = new InventoryClickEvent(m_anna.getOpenInventory(), InventoryType.SlotType.CONTAINER, _slot,
                _type, InventoryAction.UNKNOWN, _key);
        m_anna.getServer().getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());
    }

    private void drag(boolean _isRight, Integer... _slots)
    {
        Map<Integer, ItemStack> places = new LinkedHashMap<>();
        List.of(_slots).forEach(slot -> places.put(slot, diamonds(1)));
        m_anna.getServer().getPluginManager().callEvent(new InventoryDragEvent(m_anna.getOpenInventory(), null,
                m_anna.getItemOnCursor(), _isRight, places));
    }

    private int mine(int _slot)
    {
        return ItemTransfer.amountOf(new CarriedItems(m_anna).at(_slot));
    }

    private int theirs(int _slot)
    {
        return ItemTransfer.amountOf(new CarriedItems(m_ben).at(_slot));
    }

    private int held()
    {
        return ItemTransfer.amountOf(m_anna.getItemOnCursor());
    }

    private void fill(PlayerMock _player)
    {
        for (int slot = 0; slot < STORAGE_SIZE; slot++)
        {
            _player.getInventory().setItem(slot, ItemStack.of(Material.DIRT, 64));
        }
    }

    @Test
    void anItemGoesOnTheCursorThenToTheChosenSlot()
    {
        click(ClickType.LEFT, THEIR_HOTBAR);
        assertEquals(diamonds(5), m_anna.getItemOnCursor());
        assertEquals(0, theirs(0));
        assertEquals(Material.AIR, SheetServer.shown(m_anna, THEIR_HOTBAR));

        click(ClickType.LEFT, MY_BAG + 3);

        assertEquals(0, held());
        assertEquals(diamonds(5), m_anna.getInventory().getItem(12));
    }

    @Test
    void aRightClickTakesHalfThenPutsOneByOne()
    {
        click(ClickType.RIGHT, THEIR_HOTBAR);
        assertEquals(3, held());
        assertEquals(2, theirs(0));

        click(ClickType.RIGHT, MY_HOTBAR);
        click(ClickType.RIGHT, MY_HOTBAR);
        click(ClickType.RIGHT, THEIR_BAG);

        assertEquals(List.of(2, 1, 0), List.of(mine(0), theirs(9), held()));
    }

    @Test
    void aStackNeverGrowsOverItsLimit()
    {
        m_anna.getInventory().setItem(0, diamonds(62));
        click(ClickType.LEFT, THEIR_HOTBAR);

        click(ClickType.LEFT, MY_HOTBAR);

        assertEquals(List.of(64, 3), List.of(mine(0), held()));
    }

    @Test
    void aClickOnAnotherItemSwapsIt()
    {
        m_anna.getInventory().setItem(0, ItemStack.of(Material.EMERALD));
        click(ClickType.LEFT, THEIR_HOTBAR);

        click(ClickType.LEFT, MY_HOTBAR);

        assertEquals(Material.EMERALD, m_anna.getItemOnCursor().getType());
        assertEquals(5, mine(0));
    }

    @Test
    void shiftSendsTheStackToTheOtherSide()
    {
        click(ClickType.SHIFT_LEFT, THEIR_HOTBAR);
        assertEquals(List.of(5, 0), List.of(mine(0), theirs(0)));

        click(ClickType.SHIFT_RIGHT, MY_HOTBAR);
        assertEquals(List.of(0, 5), List.of(mine(0), theirs(0)));
    }

    @Test
    void shiftMovesNothingWhenTheOtherSideIsFull()
    {
        fill(m_anna);

        click(ClickType.SHIFT_LEFT, THEIR_HOTBAR);

        assertEquals(5, theirs(0));
        assertEquals(List.of("staff.sheet.full-moderator"), CommandRunner.messages(m_anna));
    }

    @Test
    void aDoubleClickGathersTheSameItemsUpToAStack()
    {
        m_anna.getInventory().setItem(4, diamonds(64));
        m_anna.getInventory().setItem(5, diamonds(10));
        click(ClickType.LEFT, THEIR_HOTBAR);

        click(ClickType.DOUBLE_CLICK, THEIR_HOTBAR);

        assertEquals(List.of(64, 0, 15), List.of(held(), mine(5), mine(4)));
    }

    @Test
    void theKeysOfTheHotbarSwap()
    {
        m_anna.getInventory().setItem(3, ItemStack.of(Material.EMERALD));

        click(ClickType.NUMBER_KEY, THEIR_HOTBAR, 3);
        assertEquals(diamonds(5), m_anna.getInventory().getItem(3));
        assertEquals(ItemStack.of(Material.EMERALD), m_ben.getInventory().getItem(0));

        click(ClickType.SWAP_OFFHAND, THEIR_HOTBAR);
        assertEquals(ItemStack.of(Material.EMERALD), m_anna.getInventory().getItemInOffHand());
        assertEquals(0, theirs(0));
    }

    @Test
    void theArmorRefusesTheOtherItems()
    {
        click(ClickType.LEFT, THEIR_HOTBAR);

        click(ClickType.LEFT, THEIR_CHESTPLATE);

        assertEquals(5, held());
    }

    @Test
    void aDragSpreadsTheStackWithoutTheButtons()
    {
        click(ClickType.LEFT, THEIR_HOTBAR);

        drag(false, THEIR_BAG, MY_BAG, 45);
        assertEquals(List.of(1, 1, 3), List.of(theirs(9), mine(9), held()));
        drag(true, THEIR_BAG, MY_BAG);

        assertEquals(List.of(2, 2, 1), List.of(theirs(9), mine(9), held()));
    }

    @Test
    void theOtherClicksMoveNothing()
    {
        click(ClickType.DROP, THEIR_HOTBAR);
        click(ClickType.CONTROL_DROP, THEIR_HOTBAR);
        click(ClickType.MIDDLE, THEIR_HOTBAR);
        assertEquals(List.of(5, 0), List.of(theirs(0), held()));
        click(ClickType.LEFT, THEIR_HOTBAR);

        click(ClickType.LEFT, InventoryView.OUTSIDE);

        assertEquals(5, held());
    }

    @Test
    void theEndOfTheSheetPutsAwayTheCursor()
    {
        click(ClickType.LEFT, THEIR_HOTBAR);

        m_anna.closeInventory();

        assertEquals(List.of(0, 5), List.of(held(), mine(0)));
    }

    @Test
    void aSaveLeavesTheItemOnTheCursor()
    {
        click(ClickType.LEFT, THEIR_HOTBAR);

        new WorldSaveEvent(m_anna.getWorld()).callEvent();

        assertEquals(List.of(5, 0), List.of(held(), mine(0)));
    }

    @Test
    void theCursorGoesInTheBagWhenThePluginStops()
    {
        click(ClickType.LEFT, THEIR_HOTBAR);

        m_server.sheets().clearCursors();

        assertEquals(List.of(0, 5), List.of(held(), mine(0)));
    }

    @Test
    void theCursorOfAFullModeratorGoesBackToThePlayer()
    {
        click(ClickType.LEFT, THEIR_HOTBAR);
        fill(m_anna);

        m_anna.closeInventory();

        assertEquals(List.of(0, 5), List.of(held(), theirs(0)));
    }

    @Test
    void theCursorFallsWhenNobodyHasRoom()
    {
        click(ClickType.LEFT, THEIR_HOTBAR);
        fill(m_anna);
        fill(m_ben);

        m_anna.closeInventory();

        assertEquals(0, held());
        assertEquals(List.of(diamonds(5)), m_anna.getWorld().getEntitiesByClass(Item.class).stream().map(Item::getItemStack)
                .toList());
    }

    @Test
    void theModeratorKeepsTheCursorWhenThePlayerLeaves()
    {
        click(ClickType.LEFT, THEIR_HOTBAR);
        m_ben.disconnect();

        click(ClickType.LEFT, THEIR_HOTBAR);
        m_server.sheets().run();

        assertEquals(List.of(0, 5), List.of(held(), mine(0)));
        assertTrue(CommandRunner.messages(m_anna).contains("staff.sheet.player-left"));
        assertFalse(new CarriedItems(m_ben).at(0).isSimilar(diamonds(1)));
    }

    @Test
    void theTraceKeepsWhatWasTakenAndGivenOnceTheCursorIsEmpty()
    {
        click(ClickType.RIGHT, THEIR_HOTBAR);
        assertEquals(List.of("STAFF_READ Ben"), m_server.trace().read());

        click(ClickType.LEFT, MY_HOTBAR);
        click(ClickType.SHIFT_LEFT, MY_HOTBAR);

        assertEquals(List.of("STAFF_READ Ben", "STAFF_TOOK Ben: GEM 3", "STAFF_GAVE Ben: GEM 3"), m_server.trace().read());
    }

    @Test
    void theTraceIgnoresAnItemThatOnlyChangesItsSlot()
    {
        click(ClickType.LEFT, THEIR_HOTBAR);
        click(ClickType.LEFT, THEIR_BAG);

        assertEquals(5, theirs(9));
        assertEquals(List.of("STAFF_READ Ben"), m_server.trace().read());
    }

    @Test
    void theTraceKeepsBothSidesOfAnExchange()
    {
        m_anna.getInventory().setItem(0, ItemStack.of(Material.EMERALD, 2));
        click(ClickType.NUMBER_KEY, THEIR_HOTBAR, 0);

        assertEquals(List.of("STAFF_READ Ben", "STAFF_GAVE Ben: emerald 2", "STAFF_TOOK Ben: GEM 5"), m_server.trace().read());
    }

    @Test
    void theTraceKeepsWhatIsOnTheCursorAtTheEndOfTheSheet()
    {
        click(ClickType.LEFT, THEIR_HOTBAR);
        m_ben.getInventory().setItem(5, ItemStack.of(Material.EMERALD));

        m_anna.closeInventory();

        assertEquals(List.of("STAFF_READ Ben", "STAFF_TOOK Ben: GEM 5"), m_server.trace().read());
    }
}
