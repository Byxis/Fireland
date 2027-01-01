package fr.byxis.fireland.hub.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandRunner;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.building.BuildServer;
import fr.byxis.fireland.hub.building.MapLock;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class MapImportTest
{
    @TempDir
    private Path m_folder;
    private BuildServer m_server;
    private FakeWork m_work;
    private MapZones m_zones;
    private ZoneReview m_review;
    private MapImport m_import;
    private CommandRunner m_commands;
    private PlayerMock m_reviewer;

    @BeforeEach
    void setUp() throws IOException
    {
        m_server = new BuildServer();
        ZoneFiles files = new ZoneFiles(m_folder);
        m_work = new FakeWork(files);
        m_zones = new MapZones(files);
        Messages messages = TestMessages.create();
        m_review = new ZoneReview(m_server.mode(), m_zones, files, m_work, messages, m_server.plugin().getLogger());
        m_import = importWithLimit(10);
        m_reviewer = m_server.join("Ben");
        m_reviewer.addAttachment(m_server.plugin(), HubPermission.MAP_PUBLISH.path(), true);
        Files.writeString(m_folder.resolve("imports").resolve("tower.schem"), "100");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private MapImport importWithLimit(int _limit)
    {
        Messages messages = TestMessages.create();
        ZoneEditor editor = new ZoneEditor(m_server.mode(), m_zones, m_review::isBusy, player -> Optional.empty(), _limit, messages);
        MapImport created = new MapImport(m_folder.resolve("imports"), m_zones, editor, m_review, m_work, messages);
        m_commands = new CommandRunner(new MapCommand(new CommandSupport(messages, null),
                new MapLock(m_server.plugin(), Set.of("world"), messages), m_zones, m_review, null, created));
        return created;
    }

    private List<String> type(String _name) throws CommandSyntaxException
    {
        return m_commands.run(m_reviewer, "map import " + _name);
    }

    @Test
    void aSchematicBecomesAZone() throws CommandSyntaxException
    {
        assertEquals(List.of("tower"), m_import.names());

        assertEquals(List.of("map.import.reading", "map.import.done"), type("tower"));

        assertEquals(Optional.of(new MapZone("tower", FakeMap.areaAt(100))), m_zones.find("tower"));
        assertEquals(List.of(), m_import.names());
        assertEquals(List.of("map-zone.exists"), type("tower"));
    }

    @Test
    void onlyAFileOfTheFolderIsRead() throws CommandSyntaxException
    {
        assertEquals(List.of("map.import.missing"), type("bridge"));
        assertEquals(List.of("map-zone.name"), type("Tower.1"));
    }

    @Test
    void anImportNeverCoversAnotherZone() throws CommandSyntaxException
    {
        m_zones.put(new MapZone("harbor", FakeMap.areaAt(105)));

        assertEquals(List.of("map.import.reading", "map-zone.overlaps"), type("tower"));

        assertEquals(Optional.empty(), m_zones.find("tower"));
    }

    @Test
    void anImportHasTheLimitOfAZone() throws CommandSyntaxException
    {
        importWithLimit(9);

        assertEquals(List.of("map.import.reading", "map-zone.too-large"), type("tower"));
    }

    @Test
    void theZoneIsBusyUntilTheLastBlock() throws CommandSyntaxException
    {
        CompletableFuture<Void> copy = new CompletableFuture<>();
        m_work.copyWith(copy);
        type("tower");

        assertTrue(m_review.isBusy("tower"));
        copy.complete(null);

        assertEquals(List.of("map.import.done"), CommandRunner.messages(m_reviewer));
    }

    @Test
    void aDamagedFileIsReported() throws CommandSyntaxException
    {
        m_work.copyWith(CompletableFuture.failedFuture(new IllegalStateException("Damaged")));

        assertEquals(List.of("map.import.reading", "map-zone.failed"), type("tower"));
    }
}
