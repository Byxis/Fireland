package fr.byxis.fireland.hub.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandRunner;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.building.BuildServer;
import fr.byxis.fireland.hub.building.MapLock;
import fr.byxis.fireland.hub.landmark.LandmarkKind;
import fr.byxis.fireland.hub.landmark.LootLink;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class MapUpdateTest
{
    private static final PlannedUpdate WINTER = new PlannedUpdate("winter", false);
    private static final PlannedUpdate NO_WINTER = new PlannedUpdate("winter", true);

    private final Messages m_messages = TestMessages.create();
    private final FakeMap m_map = new FakeMap();
    private final Set<String> m_busy = new HashSet<>();
    @TempDir
    private Path m_folder;
    private BuildServer m_server;
    private ZoneFiles m_files;
    private MapZones m_zones;
    private UpdateFiles m_updates;
    private CommandRunner m_commands;
    private PlayerMock m_reviewer;
    private UpdateState m_state = UpdateState.NOTHING;

    @BeforeEach
    void setUp()
    {
        m_server = new BuildServer();
        m_files = new ZoneFiles(m_folder);
        m_zones = new MapZones(m_files);
        m_updates = new UpdateFiles(m_folder, m_files);
        m_commands = new CommandRunner(new MapCommand(new CommandSupport(m_messages, null),
                new MapLock(m_server.plugin(), Set.of("world"), m_messages), m_zones, null,
                new MapUpdates(m_updates, m_zones, m_busy::contains, m_map, () -> m_state, m_messages), null));
        m_reviewer = m_server.join("Ben");
        m_reviewer.addAttachment(m_server.plugin(), HubPermission.MAP_PUBLISH.path(), true);
        m_map.build(0, "field");
        m_map.build(100, "beach");
        approve("harbor", 100, "port");
        approve("tower", 0, "tower");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void approve(String _zone, int _place, String _content)
    {
        m_files.approve(_zone, Set.of(new LootLink(_place, 64, 0, _content)), file -> Files.writeString(file, _place + " " + _content));
        m_zones.put(new MapZone(_zone, FakeMap.areaAt(_place)).submit("Anna").approve());
    }

    private List<String> type(String _command) throws CommandSyntaxException
    {
        return m_commands.run(m_reviewer, "map " + _command);
    }

    private MapUpdater restart()
    {
        MapUpdater updater = new MapUpdater(m_updates, m_zones, m_map, Logger.getAnonymousLogger());
        updater.run();
        m_state = updater.state();
        return updater;
    }

    private ZoneState state(String _zone)
    {
        return m_zones.find(_zone).orElseThrow().state();
    }

    private void assertOldMap()
    {
        assertEquals(Map.of(0, "field", 100, "beach"), m_map.places());
    }

    private void assertNewMap()
    {
        assertEquals(Map.of(0, "tower", 100, "port"), m_map.places());
    }

    @Test
    void theMapChangesAtTheNextStart() throws CommandSyntaxException
    {
        assertEquals(List.of("map.update.planned"), type("publish winter"));
        assertOldMap();

        assertEquals(UpdateState.DONE, restart().state());

        assertNewMap();
        assertEquals(Optional.of(WINTER), m_map.last());
        assertEquals(Optional.empty(), m_updates.next());
        assertEquals(ZoneState.BUILDING, state("harbor"));
        assertEquals(List.of(), m_zones.approved());
        assertEquals(UpdateState.NOTHING, restart().state());
    }

    @Test
    void anUpdateNeedsANewNameAndApprovedZones() throws CommandSyntaxException
    {
        assertEquals(List.of("map.update.name"), type("publish winter.2027"));
        m_busy.add("tower");
        assertEquals(List.of("map-zone.busy"), type("publish winter"));
        m_busy.clear();
        type("publish winter");
        assertEquals(List.of("map.update.already"), type("publish spring"));
        restart();

        assertEquals(List.of("map.update.empty"), type("publish spring"));
        assertEquals(List.of("map.update.exists"), type("publish winter"));
    }

    @Test
    void aCanceledUpdateLeavesTheZonesApproved() throws CommandSyntaxException
    {
        assertEquals(List.of("map.update.none"), type("cancel"));
        type("publish winter");

        assertEquals(List.of("map.update.canceled"), type("cancel"));

        assertEquals(UpdateState.NOTHING, restart().state());
        assertOldMap();
        assertEquals(List.of("harbor", "tower"), m_zones.approved());
        assertEquals(List.of("map.update.planned"), type("publish winter"));
    }

    @Test
    void theLastUpdateIsUndoneOnce() throws CommandSyntaxException
    {
        assertEquals(List.of("map.update.no-undo"), type("undo"));
        type("publish winter");
        assertEquals(List.of("map.update.already"), type("undo"));
        restart();

        assertEquals(List.of("map.update.undo-planned"), type("undo"));
        assertNewMap();
        type("cancel");
        type("undo");
        restart();

        assertOldMap();
        assertEquals(Optional.of(NO_WINTER), m_map.last());
        assertEquals(List.of("map.update.no-undo"), type("undo"));
    }

    @Test
    void aZoneApprovedAgainWaitsForTheNextUpdate() throws CommandSyntaxException
    {
        type("publish winter");
        approve("harbor", 100, "bigport");

        restart();

        assertNewMap();
        assertEquals(ZoneState.APPROVED, state("harbor"));
        assertEquals(List.of("harbor"), m_zones.approved());
    }

    @Test
    void aSubmittedZoneStaysSubmitted() throws CommandSyntaxException
    {
        type("publish winter");
        m_zones.put(m_zones.find("harbor").orElseThrow().submit("Anna"));

        restart();

        assertEquals(ZoneState.SUBMITTED, state("harbor"));
        assertEquals(List.of(), m_zones.approved());
    }

    @Test
    void aZoneWithNewLimitsMustBeApprovedAgain()
    {
        m_zones.resize(m_zones.find("harbor").orElseThrow().resize(FakeMap.areaAt(105)));

        assertEquals(List.of("tower"), m_zones.approved());
    }

    @Test
    void aDamagedFileChangesNothing() throws CommandSyntaxException
    {
        approve("tower", 0, FakeMap.DAMAGED);
        type("publish winter");

        assertEquals(UpdateState.FAILED, restart().state());

        assertOldMap();
        assertEquals(Optional.empty(), m_updates.next());
        assertEquals(List.of("harbor", "tower"), m_zones.approved());
        assertFalse(m_updates.exists("winter"));
    }

    @Test
    void anUpdateThatStopsIsTakenBack() throws CommandSyntaxException
    {
        type("publish winter");
        m_map.failAfter(1, 1);

        assertEquals(UpdateState.FAILED, restart().state());

        assertOldMap();
        assertEquals(Optional.empty(), m_map.last());
        assertEquals(List.of("harbor", "tower"), m_zones.approved());
    }

    @Test
    void anUndoThatStopsIsTakenBackAndCanBeTriedAgain() throws CommandSyntaxException
    {
        type("publish winter");
        restart();
        type("undo");
        m_map.failAfter(1, 1);

        assertEquals(UpdateState.FAILED, restart().state());

        assertNewMap();
        assertEquals(List.of("map.update.undo-planned"), type("undo"));
        restart();
        assertOldMap();
    }

    @Test
    void nobodyEntersAHalfChangedMapAndTheNextStartEndsIt() throws CommandSyntaxException
    {
        type("publish winter");
        m_map.failAfter(1, 2);

        MapUpdater stuck = restart();

        assertEquals(UpdateState.STUCK, stuck.state());
        assertFalse(isAccepted(stuck));
        assertEquals(Optional.of(WINTER), m_updates.next());
        assertEquals(List.of("map.update.begun"), type("cancel"));
        assertTrue(m_updates.exists("winter"));
        assertEquals(UpdateState.DONE, restart().state());
        assertNewMap();
        type("undo");
        restart();
        assertOldMap();
    }

    @Test
    void aStopAfterTheLastBlockOnlyFinishesTheFiles() throws CommandSyntaxException
    {
        type("publish winter");
        m_map.build(0, "tower");
        m_map.build(100, "port");
        m_map.finish(Optional.of(WINTER));
        m_map.failAfter(0, 1);

        assertEquals(UpdateState.DONE, restart().state());

        assertEquals(List.of(), m_zones.approved());
        assertEquals(Optional.empty(), m_updates.next());
    }

    @Test
    void thePlayersWaitUntilTheEnd() throws CommandSyntaxException
    {
        type("publish winter");
        CompletableFuture<Void> disk = new CompletableFuture<>();
        m_map.waitFor(disk);

        MapUpdater updater = restart();
        assertFalse(isAccepted(updater));
        disk.complete(null);

        assertTrue(isAccepted(updater));
        assertEquals(List.of("map.update.done"), join(updater));
    }

    @Test
    void theReviewersLearnThatAnUpdateFailed() throws CommandSyntaxException
    {
        approve("tower", 0, FakeMap.DAMAGED);
        type("publish winter");
        MapUpdater updater = restart();

        assertTrue(isAccepted(updater));
        assertEquals(List.of("map.update.failed"), join(updater));
        m_reviewer.addAttachment(m_server.plugin(), HubPermission.MAP_PUBLISH.path(), false);
        assertEquals(List.of(), join(updater));
    }

    private boolean isAccepted(MapUpdater _updater)
    {
        AsyncPlayerPreLoginEvent event = new AsyncPlayerPreLoginEvent("Ben", InetAddress.getLoopbackAddress(),
                UUID.randomUUID());
        new UpdateListener(_updater, m_messages).onLogin(event);
        return event.getLoginResult() == AsyncPlayerPreLoginEvent.Result.ALLOWED;
    }

    private List<String> join(MapUpdater _updater)
    {
        CommandRunner.messages(m_reviewer);
        new UpdateListener(_updater, m_messages).onJoin(new PlayerJoinEvent(m_reviewer, Component.empty()));
        return CommandRunner.messages(m_reviewer);
    }

    @Test
    void aZoneThatWouldBreakSomethingTodayStaysOut() throws CommandSyntaxException
    {
        type("publish winter");
        m_map.refuse("tower", LandmarkKind.CONTAINER);
        m_map.refuse("port", LandmarkKind.LOOT);

        MapUpdater updater = restart();

        assertEquals(UpdateState.DONE, updater.state());
        assertEquals(Map.of(0, "field", 100, "port"), m_map.places());
        assertEquals(List.of("tower"), updater.leftOut());
        assertEquals(List.of("tower"), m_zones.approved());
        assertEquals(List.of("map.update.done", "map.update.left-out"), join(updater));
        type("undo");
        restart();
        assertOldMap();
    }

    @Test
    void anUpdateWithoutAnyZoneLeftIsForgotten() throws CommandSyntaxException
    {
        type("publish winter");
        m_map.refuse("tower", LandmarkKind.NEST);
        m_map.refuse("port", LandmarkKind.NEST);

        assertEquals(UpdateState.FAILED, restart().state());

        assertOldMap();
        assertEquals(List.of("map.update.planned"), type("publish winter"));
    }

    @Test
    void anUndoNeverLeavesAZoneOut() throws CommandSyntaxException
    {
        type("publish winter");
        restart();
        m_map.refuse("field", LandmarkKind.CONTAINER);
        type("undo");

        assertEquals(UpdateState.DONE, restart().state());

        assertOldMap();
    }

    @Test
    void onlyANewLootLinkIsAlsoANewVersion() throws CommandSyntaxException
    {
        type("publish winter");
        m_files.approve("harbor", Set.of(), file -> Files.writeString(file, "100 port"));

        restart();

        assertEquals(List.of("harbor"), m_zones.approved());
    }
}
