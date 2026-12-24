package fr.byxis.fireland.hub.moderation.sheet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.ResourcePack;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.hub.CommandRunner;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class PlayerSheetsTest
{
    private static final int FIRST_HOTBAR_SLOT = 27;
    private static final int SECOND_HOTBAR_SLOT = 28;
    private static final int STATE_SLOT = 46;
    private static final int COMBAT_SLOT = 47;
    private static final int BACKPACK_SLOT = 50;
    private static final int MOVE_SLOT = 51;
    private static final int OWN_FIRST_HOTBAR_SLOT = 81;
    private static final int GO_SLOT = 52;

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
        m_ben.getInventory().setItem(0, ItemStack.of(Material.DIAMOND));
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void open(PlayerMock _target)
    {
        m_server.sheets().open(m_anna, SheetServer.known(_target), click ->
        {
        });
    }

    private void leaveWithAFile()
    {
        PlayerFile.write(m_files, m_ben.getUniqueId());
        m_ben.disconnect();
        CommandRunner.messages(m_anna);
    }

    private void click(ClickType _type, int _slot)
    {
        m_anna.simulateInventoryClick(m_anna.getOpenInventory(), _type, _slot);
    }

    private boolean isSheetOpen()
    {
        Inventory opened = m_anna.getOpenInventory().getTopInventory();
        return opened != null && opened.getHolder() instanceof Menu;
    }

    @Test
    void showsTheItemsAndTheState()
    {
        open(m_ben);

        assertEquals(Material.DIAMOND, SheetServer.shown(m_anna, FIRST_HOTBAR_SLOT));
        assertEquals(Material.GOLDEN_APPLE, SheetServer.shown(m_anna, STATE_SLOT));
        assertEquals(Material.WOODEN_SWORD, SheetServer.shown(m_anna, COMBAT_SLOT));
    }

    @Test
    void theResourcePackDrawsEachMenu()
    {
        open(m_ben);
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
        m_server.fighters().add(m_ben);
        m_server.sheets().run();
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));

        leaveWithAFile();
        open(m_ben);
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
        m_server.sheets().open(m_anna, new KnownPlayer(new UUID(0, 5), "Dora"), click ->
        {
        });
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
    }

    @Test
    void readsThePlayerAgain()
    {
        open(m_ben);
        m_ben.getInventory().setItem(0, ItemStack.of(Material.EMERALD));
        m_server.fighters().add(m_ben);

        m_server.sheets().run();

        assertEquals(Material.EMERALD, SheetServer.shown(m_anna, FIRST_HOTBAR_SLOT));
        assertEquals(Material.IRON_SWORD, SheetServer.shown(m_anna, COMBAT_SLOT));
    }

    @Test
    void aLeftClickTakesTheStackAndClosesItsBackpackFirst()
    {
        m_ben.getInventory().setItem(0, ItemStack.of(Material.DIAMOND, 5));
        open(m_ben);

        click(ClickType.LEFT, FIRST_HOTBAR_SLOT);

        assertTrue(new CarriedItems(m_ben).at(0).isEmpty());
        assertEquals(ItemStack.of(Material.DIAMOND, 5), m_anna.getInventory().getItem(0));
        assertEquals(Material.AIR, SheetServer.shown(m_anna, FIRST_HOTBAR_SLOT));
        assertEquals(List.of(Material.DIAMOND), m_server.closed());
    }

    @Test
    void aRightClickTakesOne()
    {
        m_ben.getInventory().setItem(0, ItemStack.of(Material.DIAMOND, 5));
        open(m_ben);

        click(ClickType.RIGHT, FIRST_HOTBAR_SLOT);

        assertEquals(ItemStack.of(Material.DIAMOND, 4), m_ben.getInventory().getItem(0));
        assertEquals(ItemStack.of(Material.DIAMOND), m_anna.getInventory().getItem(0));
        assertEquals(List.of("STAFF_READ Ben", "STAFF_TOOK Ben: GEM 1"), m_server.trace().read());
    }

    @Test
    void takesNothingWhenThePlayerMovedTheItem()
    {
        open(m_ben);
        m_ben.getInventory().setItem(0, ItemStack.of(Material.EMERALD));

        click(ClickType.LEFT, FIRST_HOTBAR_SLOT);

        assertEquals(ItemStack.of(Material.EMERALD), m_ben.getInventory().getItem(0));
        assertTrue(m_anna.getInventory().isEmpty());
        assertEquals(Material.EMERALD, SheetServer.shown(m_anna, FIRST_HOTBAR_SLOT));
    }

    @Test
    void takesNothingFromADeadPlayer()
    {
        open(m_ben);
        m_ben.setHealth(0);
        m_ben.getInventory().setItem(0, ItemStack.of(Material.DIAMOND));

        click(ClickType.LEFT, FIRST_HOTBAR_SLOT);

        assertFalse(isSheetOpen());
        assertTrue(m_anna.getInventory().isEmpty());
        assertTrue(CommandRunner.messages(m_anna).contains("staff.sheet.player-dead"));
    }

    @Test
    void refusesWhenTheInventoryOfTheModeratorIsFull()
    {
        for (int slot = 0; slot < 36; slot++)
        {
            m_anna.getInventory().setItem(slot, ItemStack.of(Material.DIRT, 64));
        }
        open(m_ben);

        click(ClickType.LEFT, FIRST_HOTBAR_SLOT);

        assertEquals(ItemStack.of(Material.DIAMOND), m_ben.getInventory().getItem(0));
        assertEquals(List.of("staff.sheet.full-moderator"), CommandRunner.messages(m_anna));
    }

    @Test
    void givesAnItemOfTheModerator()
    {
        m_anna.getInventory().setItem(0, ItemStack.of(Material.EMERALD, 2));
        open(m_ben);

        click(ClickType.RIGHT, OWN_FIRST_HOTBAR_SLOT);
        assertEquals(ItemStack.of(Material.EMERALD), m_ben.getInventory().getItem(1));
        assertEquals(Material.EMERALD, SheetServer.shown(m_anna, SECOND_HOTBAR_SLOT));
        click(ClickType.LEFT, OWN_FIRST_HOTBAR_SLOT);
        click(ClickType.LEFT, OWN_FIRST_HOTBAR_SLOT);
        click(ClickType.LEFT, MOVE_SLOT);

        assertTrue(new CarriedItems(m_anna).at(0).isEmpty());
        assertEquals(ItemStack.of(Material.EMERALD, 2), m_ben.getInventory().getItem(1));
        assertEquals(List.of("STAFF_READ Ben", "STAFF_GAVE Ben: emerald 1", "STAFF_GAVE Ben: emerald 1"), m_server.trace().read());
    }

    @Test
    void keepsTheItemWhenTheInventoryOfThePlayerIsFull()
    {
        for (int slot = 0; slot < 36; slot++)
        {
            m_ben.getInventory().setItem(slot, ItemStack.of(Material.DIRT, 64));
        }
        m_anna.getInventory().setItem(0, ItemStack.of(Material.EMERALD));
        open(m_ben);

        click(ClickType.LEFT, OWN_FIRST_HOTBAR_SLOT);

        assertEquals(ItemStack.of(Material.EMERALD), m_anna.getInventory().getItem(0));
        assertEquals(List.of("staff.sheet.full-player"), CommandRunner.messages(m_anna));
    }

    @Test
    void aPlayerWhoIsAwayFindsTheChanges()
    {
        m_ben.getInventory().setItem(39, ItemStack.of(Material.IRON_HELMET));
        m_anna.getInventory().setItem(8, ItemStack.of(Material.EMERALD));
        leaveWithAFile();
        open(m_ben);
        click(ClickType.LEFT, FIRST_HOTBAR_SLOT);
        click(ClickType.LEFT, SECOND_HOTBAR_SLOT);
        open(m_ben);
        assertEquals(Material.AIR, SheetServer.shown(m_anna, FIRST_HOTBAR_SLOT));
        click(ClickType.LEFT, OWN_FIRST_HOTBAR_SLOT + 8);

        m_ben.reconnect();

        assertFalse(isSheetOpen());
        assertEquals(ItemStack.of(Material.DIAMOND), m_anna.getInventory().getItem(0));
        assertTrue(new CarriedItems(m_anna).at(8).isEmpty());
        assertEquals(ItemStack.of(Material.EMERALD), m_ben.getInventory().getItem(0));
    }

    @Test
    void aFastReconnectionClosesTheSheet()
    {
        open(m_ben);
        m_ben.disconnect();

        m_ben.reconnect();

        assertFalse(isSheetOpen());
    }

    @Test
    void searchesTheBackpackAndGoesToThePlayer()
    {
        open(m_ben);
        m_anna.simulateInventoryClick(m_anna.getOpenInventory(), ClickType.LEFT, BACKPACK_SLOT);
        m_anna.simulateInventoryClick(m_anna.getOpenInventory(), ClickType.LEFT, GO_SLOT);

        assertEquals(List.of(Material.DIAMOND), m_server.searched());
        assertEquals(List.of(m_ben), m_server.watched());
        assertFalse(isSheetOpen());
    }

    @Test
    void closesWhenThePlayerLeaves()
    {
        open(m_ben);
        leaveWithAFile();

        m_server.sheets().run();

        assertFalse(isSheetOpen());
        assertEquals(List.of("staff.sheet.player-left"), CommandRunner.messages(m_anna));
    }

    @Test
    void showsTheItemsOfAPlayerWhoIsAway()
    {
        leaveWithAFile();

        open(m_ben);
        m_server.sheets().run();
        m_anna.simulateInventoryClick(m_anna.getOpenInventory(), ClickType.LEFT, BACKPACK_SLOT);

        assertEquals(Material.DIAMOND, SheetServer.shown(m_anna, FIRST_HOTBAR_SLOT));
        assertEquals(Material.BARRIER, SheetServer.shown(m_anna, SECOND_HOTBAR_SLOT));
        assertEquals(Material.IRON_HELMET, SheetServer.shown(m_anna, 36));
        assertEquals(Material.CLOCK, SheetServer.shown(m_anna, STATE_SLOT));
        assertEquals(List.of(Material.DIAMOND, Material.IRON_HELMET), m_server.searched());
    }

    @Test
    void closesWhenThePlayerComesBack()
    {
        leaveWithAFile();
        open(m_ben);

        m_ben.reconnect();

        assertFalse(isSheetOpen());
        assertTrue(CommandRunner.messages(m_anna).contains("staff.sheet.player-back"));
    }

    @Test
    void theRestOpensWithoutAFile()
    {
        m_server.sheets().open(m_anna, new KnownPlayer(new UUID(0, 5), "Dora"), click ->
        {
        });

        assertTrue(isSheetOpen());
        assertEquals(List.of("staff.sheet.no-file"), CommandRunner.messages(m_anna));
    }

    @Test
    void refusesTheirOwnSheet()
    {
        open(m_anna);

        assertFalse(isSheetOpen());
        assertEquals(List.of("staff.sheet.self"), CommandRunner.messages(m_anna));
    }
}
