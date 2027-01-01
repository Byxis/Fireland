package fr.byxis.fireland.hub.map.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.command.CommandRunner;
import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuListener;
import fr.byxis.fireland.core.menu.ResourcePack;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.building.BuildServer;
import fr.byxis.fireland.hub.map.Area;
import fr.byxis.fireland.hub.map.FakeWork;
import fr.byxis.fireland.hub.map.MapZone;
import fr.byxis.fireland.hub.map.MapZones;
import fr.byxis.fireland.hub.map.ZoneEditor;
import fr.byxis.fireland.hub.map.ZoneFiles;
import fr.byxis.fireland.hub.map.ZoneReview;
import fr.byxis.fireland.hub.map.ZoneState;
import fr.byxis.fireland.hub.map.border.BorderPainter;
import fr.byxis.fireland.hub.map.border.ZoneBorders;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ZoneMenuTest
{
    private static final Area HARBOR = new Area(0, 0, 40, 40);
    private static final int REVIEW_TAB = 4;
    private static final int FIRST_ZONE = 10;
    private static final int NEW = 46;
    private static final int BORDERS = 49;
    private static final int NEXT = 52;
    private static final int GO = 6;
    private static final int APPROVE = 13;
    private static final int REFUSE = 16;
    private static final int SEND = 31;
    private static final int RESIZE = 37;
    private static final int REFRESH = 40;
    private static final int DELETE = 43;

    private final FakeQuestions m_questions = new FakeQuestions();
    @TempDir
    private Path m_folder;
    private BuildServer m_server;
    private MapZones m_zones;
    private ZoneBorders m_borders;
    private ZoneSketches m_sketches;
    private ZoneMenu m_menu;
    private Block m_target;
    private PlayerMock m_builder;

    @BeforeEach
    void setUp()
    {
        m_server = new BuildServer();
        ZoneFiles files = new ZoneFiles(m_folder);
        m_zones = new MapZones(files);
        Messages messages = TestMessages.create();
        ZoneReview review = new ZoneReview(m_server.mode(), m_zones, files, new FakeWork(files), messages,
                m_server.plugin().getLogger());
        ZoneEditor editor = new ZoneEditor(m_server.mode(), m_zones, review::isBusy, player -> Optional.empty(), 100, messages);
        m_sketches = new ZoneSketches(m_server.plugin(), m_server.mode(), m_zones, editor, m_questions,
                player -> Optional.ofNullable(m_target), messages);
        m_borders = new ZoneBorders(m_server.plugin(), m_server.mode(), m_zones, m_sketches::areaOf,
                new BorderPainter(m_server.plugin(), messages));
        m_menu = new ZoneMenu(m_zones, new ZoneSheet(m_zones, editor, review, m_sketches, m_questions, messages), m_sketches,
                m_borders, messages);
        m_server.get().getPluginManager().registerEvents(new MenuListener(Runnable::run, player -> false), m_server.plugin());
        m_server.get().getPluginManager().registerEvents(new SketchListener(m_sketches, m_borders), m_server.plugin());
        m_builder = m_server.join("Anna");
        m_server.mode().enter(m_builder);
        place(m_builder, 200);
        CommandRunner.messages(m_builder);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void place(Player _player, int _x)
    {
        _player.teleport(new Location(m_server.buildWorld(), _x, 64, 5));
    }

    private void clickAt(int _x, int _z)
    {
        m_target = m_server.buildWorld().getBlockAt(_x, 63, _z);
        PlayerInteractEvent click = new PlayerInteractEvent(m_builder, Action.LEFT_CLICK_AIR,
                m_builder.getInventory().getItemInMainHand(), null, BlockFace.SELF, EquipmentSlot.HAND);
        click.callEvent();
    }

    private void allowReview()
    {
        m_builder.addAttachment(m_server.plugin(), HubPermission.MAP_PUBLISH.path(), true);
    }

    private MapZone harbor()
    {
        return m_zones.find("harbor").orElseThrow();
    }

    private String icon(int _slot)
    {
        ItemStack item = m_builder.getOpenInventory().getTopInventory().getItem(_slot);
        return item == null ? "" : PlainTextComponentSerializer.plainText().serialize(item.getItemMeta().displayName());
    }

    private boolean hasMenu()
    {
        Inventory top = m_builder.getOpenInventory().getTopInventory();
        return top != null && top.getHolder() instanceof Menu;
    }

    private long countTools()
    {
        return Stream.of(m_builder.getInventory().getStorageContents()).filter(m_sketches::isTool).count();
    }

    @Test
    void aZoneIsCreatedWithTwoClicksAndAName()
    {
        m_menu.open(m_builder);
        m_builder.simulateInventoryClick(NEW);
        assertFalse(hasMenu());
        assertTrue(m_sketches.isTool(m_builder.getInventory().getItemInMainHand()));

        clickAt(40, 0);
        clickAt(40, 0);
        m_target = m_server.buildWorld().getBlockAt(0, 63, 40);
        assertEquals(Optional.of(HARBOR), m_sketches.areaOf(m_builder));
        clickAt(0, 40);
        m_questions.answer("Harbor");

        assertEquals(new MapZone("harbor", HARBOR), harbor());
        assertEquals(0, countTools());
        assertEquals(Optional.empty(), m_sketches.hintFor(m_builder));
    }

    @Test
    void aWrongNameIsAskedAgainWithoutTheCorners()
    {
        m_zones.put(new MapZone("market", new Area(300, 0, 340, 40)));
        m_sketches.start(m_builder, null);
        clickAt(0, 0);
        clickAt(40, 40);

        m_questions.answer("Market");
        assertEquals(HubMessage.ZONE_EXISTS, m_questions.problem());
        m_questions.answer("!");
        assertEquals(HubMessage.ZONE_NAME, m_questions.problem());
        m_questions.answer("harbor");

        assertEquals(HARBOR, harbor().area());
    }

    @Test
    void wrongCornersAreChosenAgain()
    {
        m_zones.put(new MapZone("harbor", HARBOR));
        m_sketches.start(m_builder, null);
        clickAt(20, 20);
        clickAt(60, 60);

        assertFalse(m_questions.isAsking());
        assertEquals(1, countTools());
        clickAt(50, 50);
        clickAt(80, 80);
        assertTrue(m_questions.isAsking());
    }

    @Test
    void theSkyIsNotACorner()
    {
        m_sketches.start(m_builder, null);
        CommandRunner.messages(m_builder);

        m_sketches.click(m_builder);

        assertEquals(List.of("map-zone.corners.no-block"), CommandRunner.messages(m_builder));
    }

    @Test
    void theToolNeverBreaksABlock()
    {
        m_sketches.start(m_builder, null);
        Block block = m_server.buildWorld().getBlockAt(3, 63, 3);
        PlayerInteractEvent click = new PlayerInteractEvent(m_builder, Action.LEFT_CLICK_BLOCK,
                m_builder.getInventory().getItemInMainHand(), block, BlockFace.UP, EquipmentSlot.HAND);

        click.callEvent();

        assertTrue(click.isCancelled());
    }

    @Test
    void theListSplitsTheZonesByState()
    {
        m_zones.put(new MapZone("harbor", HARBOR));
        m_zones.put(new MapZone("market", new Area(50, 0, 60, 10)).submit("Ben"));
        m_menu.open(m_builder);
        assertEquals("map-zone.menu.zone", icon(FIRST_ZONE));
        assertEquals("", icon(FIRST_ZONE + 3));
        assertEquals(Set.of(), ResourcePack.missingFor(m_builder));

        m_builder.simulateInventoryClick(REVIEW_TAB);

        assertEquals("map-zone.menu.zone", icon(FIRST_ZONE));
        assertEquals(Set.of(), ResourcePack.missingFor(m_builder));
        m_builder.simulateInventoryClick(REVIEW_TAB + 3);
        assertEquals("map-zone.menu.empty", icon(22));
        assertEquals(Set.of(), ResourcePack.missingFor(m_builder));
    }

    @Test
    void theListHasPages()
    {
        for (int index = 0; index < 7; index++)
        {
            m_zones.put(new MapZone("a-very-long-zone-name-" + index, new Area(index * 20, 0, index * 20 + 9, 9)));
        }
        m_menu.open(m_builder);
        assertEquals("map-zone.menu.zone", icon(FIRST_ZONE + 24));
        assertEquals(Set.of(), ResourcePack.missingFor(m_builder));

        m_builder.simulateInventoryClick(NEXT);

        assertEquals("map-zone.menu.zone", icon(FIRST_ZONE));
        assertEquals("", icon(FIRST_ZONE + 3));
        assertEquals("", icon(NEXT));
    }

    @Test
    void theBordersAreHiddenFromTheMenu()
    {
        m_menu.open(m_builder);

        m_builder.simulateInventoryClick(BORDERS);

        assertFalse(m_borders.isShown(m_builder));
        assertEquals("map-zone.menu.borders-hidden", icon(BORDERS));
        assertEquals(Set.of(), ResourcePack.missingFor(m_builder));
    }

    @Test
    void theSheetOfTheZoneOpensInsideIt()
    {
        m_zones.put(new MapZone("harbor", HARBOR));
        place(m_builder, 5);
        m_menu.open(m_builder);
        assertEquals("map-zone.sheet.send", icon(SEND));
        assertEquals("", icon(DELETE));
        assertEquals(Set.of(), ResourcePack.missingFor(m_builder));

        m_builder.simulateInventoryClick(SEND);

        assertEquals(ZoneState.SUBMITTED, harbor().state());
        m_menu.open(m_builder);
        assertEquals("", icon(SEND));
        assertEquals("", icon(APPROVE));
        assertEquals(Set.of(), ResourcePack.missingFor(m_builder));
    }

    @Test
    void aReviewerSeesFirstWhatWaitsForThem()
    {
        m_zones.put(new MapZone("harbor", HARBOR).submit("Ben"));
        allowReview();
        m_menu.open(m_builder);
        m_builder.simulateInventoryClick(FIRST_ZONE);
        assertEquals("map-zone.sheet.approve", icon(APPROVE));
        assertEquals(Set.of(), ResourcePack.missingFor(m_builder));
        assertEquals("map-zone.sheet.go", icon(GO));

        m_builder.simulateInventoryClick(APPROVE);

        assertEquals(ZoneState.APPROVED, harbor().state());
    }

    @Test
    void aRefusalNeedsAReason()
    {
        m_zones.put(new MapZone("harbor", HARBOR).submit("Ben"));
        allowReview();
        place(m_builder, 5);
        m_menu.open(m_builder);
        m_builder.simulateInventoryClick(REFUSE);

        m_questions.answer("");
        assertEquals(ZoneState.SUBMITTED, harbor().state());
        m_questions.answer("The roof is too high");

        assertEquals(ZoneState.REFUSED, harbor().state());
        assertEquals("The roof is too high", harbor().reason());
        m_menu.open(m_builder);
        assertEquals("map-zone.sheet.send", icon(SEND));
        assertEquals(Set.of(), ResourcePack.missingFor(m_builder));
    }

    @Test
    void theSizeChangesWithTwoClicks()
    {
        m_zones.put(new MapZone("harbor", HARBOR));
        place(m_builder, 5);
        m_menu.open(m_builder);
        m_builder.simulateInventoryClick(RESIZE);

        clickAt(0, 0);
        clickAt(20, 20);

        assertEquals(new Area(0, 0, 20, 20), harbor().area());
        assertFalse(m_questions.isAsking());
        assertEquals(0, countTools());
    }

    @Test
    void theWorkIsLostOnlyAfterAConfirmation()
    {
        m_zones.put(new MapZone("harbor", HARBOR).submit("Ben"));
        allowReview();
        place(m_builder, 5);
        m_menu.open(m_builder);
        m_builder.simulateInventoryClick(REFRESH);
        assertEquals(ZoneState.SUBMITTED, harbor().state());
        m_questions.answer("");
        assertEquals(ZoneState.BUILDING, harbor().state());

        m_menu.open(m_builder);
        m_builder.simulateInventoryClick(DELETE);
        assertTrue(m_zones.find("harbor").isPresent());
        m_questions.answer("");

        assertTrue(m_zones.find("harbor").isEmpty());
    }

    @Test
    void aCancelledConfirmationComesBackToTheSheet()
    {
        m_zones.put(new MapZone("harbor", HARBOR));
        place(m_builder, 5);
        m_menu.open(m_builder);
        m_builder.simulateInventoryClick(REFRESH);

        m_questions.cancel();

        assertTrue(hasMenu());
        assertEquals(ZoneState.BUILDING, harbor().state());
    }

    @Test
    void aZoneDeletedMeanwhileIsNotUsed()
    {
        m_zones.put(new MapZone("harbor", HARBOR));
        place(m_builder, 5);
        m_menu.open(m_builder);
        m_zones.remove("harbor");
        CommandRunner.messages(m_builder);

        m_builder.simulateInventoryClick(SEND);

        assertEquals(List.of("map-zone.unknown"), CommandRunner.messages(m_builder));
        assertFalse(hasMenu());
    }

    @Test
    void theToolGoesAwayWithThePlayer()
    {
        m_builder.getInventory().setItem(0, new ItemStack(Material.STONE));
        m_sketches.start(m_builder, null);
        assertEquals(Material.STONE, m_builder.getInventory().getItem(0).getType());
        m_sketches.start(m_builder, null);
        assertEquals(1, countTools());

        m_sketches.stop(m_builder);

        assertNull(m_builder.getInventory().getItem(1));
    }
}
