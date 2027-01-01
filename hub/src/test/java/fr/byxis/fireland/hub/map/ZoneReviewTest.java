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
import fr.byxis.fireland.hub.landmark.Landmark;
import fr.byxis.fireland.hub.landmark.LandmarkKind;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ZoneReviewTest
{
    private static final Area AREA = new Area(0, 0, 30, 30);

    @TempDir
    private Path m_folder;
    private BuildServer m_server;
    private ZoneFiles m_files;
    private MapZones m_zones;
    private ZoneReview m_review;
    private CommandRunner m_commands;
    private PlayerMock m_builder;
    private PlayerMock m_reviewer;
    private FakeWork m_work;

    @BeforeEach
    void setUp()
    {
        m_server = new BuildServer();
        m_files = new ZoneFiles(m_folder);
        m_work = new FakeWork(m_files);
        m_zones = new MapZones(m_files);
        Messages messages = TestMessages.create();
        m_review = new ZoneReview(m_server.mode(), m_zones, m_files, m_work, messages, m_server.plugin().getLogger());
        m_commands = new CommandRunner(new MapCommand(new CommandSupport(messages, null),
                new MapLock(m_server.plugin(), Set.of("world"), messages), m_zones, m_review, null, null));
        m_builder = m_server.join("Anna");
        m_reviewer = m_server.join("Ben");
        m_reviewer.addAttachment(m_server.plugin(), HubPermission.MAP_PUBLISH.path(), true);
        m_zones.put(new MapZone("harbor", AREA));
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private MapZone harbor()
    {
        return m_zones.find("harbor").orElseThrow();
    }

    private List<String> type(String _command) throws CommandSyntaxException
    {
        return m_commands.run(m_reviewer, "map " + _command);
    }

    private void submit()
    {
        m_review.submit(m_builder, harbor());
        CommandRunner.messages(m_builder);
        CommandRunner.messages(m_reviewer);
    }

    @Test
    void aCheckChangesNothing()
    {
        m_work.compareWith(CompletableFuture.completedFuture(new ZoneDifference(12, 3)));

        m_review.check(m_builder, harbor());

        assertEquals(List.of("map-zone.checking", "map-zone.checked", "map-zone.around"), CommandRunner.messages(m_builder));
        assertEquals(new MapZone("harbor", AREA), harbor());
    }

    @Test
    void aSubmissionTellsTheReviewers()
    {
        m_review.submit(m_builder, harbor());

        assertEquals(List.of("map-zone.checking", "map-zone.checked", "map-zone.sent"), CommandRunner.messages(m_builder));
        assertEquals(List.of("map-zone.to-review"), CommandRunner.messages(m_reviewer));
        assertEquals(new MapZone("harbor", AREA).submit("Anna"), harbor());
        m_review.join(m_reviewer);
        m_review.join(m_builder);
        assertEquals(List.of("map-zone.to-review"), CommandRunner.messages(m_reviewer));
        assertEquals(List.of(), CommandRunner.messages(m_builder));
    }

    @Test
    void onlyASubmittedZoneIsReviewed() throws CommandSyntaxException
    {
        assertEquals(List.of("map-zone.not-submitted"), type("approve harbor"));
        assertEquals(List.of("map-zone.not-submitted"), type("refuse harbor too high"));
        assertEquals(List.of("map-zone.unknown"), type("approve market"));
        assertFalse(Files.exists(m_files.approved("harbor")));
    }

    @Test
    void anApprovedZoneIsAFileAndCanBeApprovedAgain() throws CommandSyntaxException
    {
        submit();

        assertEquals(List.of("map-zone.freezing", "map-zone.frozen"), type("approve harbor"));
        assertEquals(ZoneState.APPROVED, harbor().state());
        assertTrue(Files.exists(m_files.approved("harbor")));
        assertEquals(List.of("map-zone.freezing", "map-zone.frozen"), type("approve harbor"));
    }

    @Test
    void theReviewerKnowsThatSomebodyBuildsInside() throws CommandSyntaxException
    {
        submit();
        m_server.mode().enter(m_builder);
        m_builder.setLocation(m_server.buildWorld().getSpawnLocation().set(100, 64, 100));
        assertEquals(List.of("map-zone.freezing", "map-zone.frozen"), type("approve harbor"));
        m_builder.setLocation(m_server.buildWorld().getSpawnLocation().set(10, 64, 10));

        assertEquals(List.of("map-zone.freezing", "map-zone.frozen", "map-zone.used"), type("approve harbor"));
    }

    @Test
    void aRefusalGivesItsReasonNowAndAtTheNextConnection() throws CommandSyntaxException
    {
        submit();

        assertEquals(List.of("map-zone.given-back"), type("refuse harbor the roof is too high"));

        assertEquals("the roof is too high", harbor().reason());
        assertEquals(List.of("map-zone.to-change"), CommandRunner.messages(m_builder));
        m_review.join(m_builder);
        m_review.join(m_reviewer);
        assertEquals(List.of("map-zone.to-change"), CommandRunner.messages(m_builder));
        assertEquals(List.of(), CommandRunner.messages(m_reviewer));
    }

    @Test
    void aRefusalTakesBackTheApprovalOfTheSameVersionOnly() throws CommandSyntaxException
    {
        submit();
        type("approve harbor");
        submit();
        type("refuse harbor no");
        assertTrue(Files.exists(m_files.approved("harbor")));

        submit();
        type("approve harbor");
        type("refuse harbor no");

        assertFalse(Files.exists(m_files.approved("harbor")));
        assertEquals(ZoneState.REFUSED, harbor().state());
    }

    @Test
    void aDeletedZoneFreesItsPlaceEvenAfterARestart() throws CommandSyntaxException
    {
        submit();
        type("approve harbor");

        m_review.delete(m_reviewer, harbor());

        assertEquals(List.of("map-zone.deleted"), CommandRunner.messages(m_reviewer));
        assertFalse(Files.exists(m_files.approved("harbor")));
        assertTrue(m_zones.all().isEmpty());
        assertTrue(new MapZones(m_files).all().isEmpty());
    }

    @Test
    void aZoneIsReadOnlyOnceAtTheSameTime() throws CommandSyntaxException
    {
        submit();
        CompletableFuture<Void> copy = new CompletableFuture<>();
        m_work.copyWith(copy);
        assertEquals(List.of("map-zone.freezing"), type("approve harbor"));
        assertTrue(m_review.isBusy("harbor"));

        assertEquals(List.of("map-zone.busy"), type("approve harbor"));
        assertEquals(List.of("map-zone.busy"), type("refuse harbor no"));
        m_review.delete(m_reviewer, harbor());
        assertEquals(List.of("map-zone.busy"), CommandRunner.messages(m_reviewer));
        m_review.submit(m_builder, harbor());
        assertEquals(List.of("map-zone.busy"), CommandRunner.messages(m_builder));

        copy.complete(null);
        assertFalse(m_review.isBusy("harbor"));
        assertEquals(List.of("map-zone.frozen"), CommandRunner.messages(m_reviewer));
    }

    @Test
    void aFailureIsToldAndChangesNothing() throws CommandSyntaxException
    {
        submit();
        m_work.copyWith(CompletableFuture.failedFuture(new IOException("The disk is full")));

        assertEquals(List.of("map-zone.freezing", "map-zone.failed"), type("approve harbor"));

        assertEquals(ZoneState.SUBMITTED, harbor().state());
        assertFalse(m_review.isBusy("harbor"));
    }

    private static Landmark landmark(LandmarkKind _kind)
    {
        return new Landmark(_kind, "north", 1, 64, 1, blocks -> false);
    }

    @Test
    void aZoneThatBreaksSomethingIsNotApproved() throws CommandSyntaxException
    {
        m_work.problems().add(landmark(LandmarkKind.NEST));
        m_review.submit(m_builder, harbor());
        assertTrue(CommandRunner.messages(m_builder).contains("map-zone.problem"));

        assertEquals(List.of("map-zone.freezing", "map-zone.problem", "map-zone.blocked"), lastOf(type("approve harbor"), 3));
        assertEquals("map-zone.blocked", type("approve harbor confirm").getLast());
        assertEquals(ZoneState.SUBMITTED, harbor().state());
        assertFalse(Files.exists(m_files.approved("harbor")));
    }

    private static List<String> lastOf(List<String> _messages, int _count)
    {
        return _messages.subList(_messages.size() - _count, _messages.size());
    }

    @Test
    void aReviewerCanAcceptToLoseLootChests() throws CommandSyntaxException
    {
        submit();
        for (int chest = 0; chest < 10; chest++)
        {
            m_work.problems().add(landmark(LandmarkKind.LOOT));
        }

        assertEquals(List.of("map-zone.more-problems", "map-zone.confirm"), lastOf(type("approve harbor"), 2));
        assertEquals("map-zone.frozen", type("approve harbor confirm").getLast());

        assertEquals(ZoneState.APPROVED, harbor().state());
    }
}
