package fr.byxis.fireland.hub.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.hub.CommandRunner;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.building.BuildCommand;
import fr.byxis.fireland.hub.building.BuildServer;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ZoneEditorTest
{
    private static final Area HARBOR = new Area(-20, -20, 40, 40);

    private final Set<String> m_busy = new HashSet<>();
    @TempDir
    private Path m_folder;
    private BuildServer m_server;
    private MapZones m_zones;
    private Area m_selection = HARBOR;
    private PlayerMock m_builder;
    private CommandRunner m_commands;
    private ZoneBar m_bar;

    @BeforeEach
    void setUp()
    {
        m_server = new BuildServer();
        m_zones = new MapZones(new ZoneFiles(m_folder));
        Messages messages = TestMessages.create();
        ZoneEditor editor = new ZoneEditor(m_server.mode(), m_zones, m_busy::contains,
                player -> Optional.ofNullable(m_selection), 100, messages);
        ZoneReview review = new ZoneReview(m_server.mode(), m_zones, null, null, null, null, messages, null);
        CommandSupport support = new CommandSupport(messages, null);
        m_commands = new CommandRunner(new BuildCommand(support, m_server.mode(), null, editor::list,
                new ZoneCommand(support, m_zones, editor, review).build()));
        m_bar = new ZoneBar(m_server.mode(), m_zones, messages);
        m_builder = m_server.join("Anna");
        m_server.mode().enter(m_builder);
        CommandRunner.messages(m_builder);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private List<String> type(String _command) throws CommandSyntaxException
    {
        return m_commands.run(m_builder, "build " + _command);
    }

    @Test
    void aZoneIsCreatedFromTheSelectionThenResized() throws CommandSyntaxException
    {
        assertEquals(List.of("map-zone.created"), type("zone create harbor"));
        assertEquals(Optional.of(new MapZone("harbor", HARBOR)), m_zones.find("harbor"));
        m_zones.put(new MapZone("harbor", HARBOR).submit("Anna").approve());
        m_selection = HARBOR.grow(5);

        assertEquals(List.of("map-zone.resized"), type("zone resize harbor"));

        assertEquals(Optional.of(new MapZone("harbor", HARBOR.grow(5))), m_zones.find("harbor"));
    }

    @Test
    void aWrongZoneIsRefused() throws CommandSyntaxException
    {
        type("zone create harbor");

        assertEquals(List.of("map-zone.exists"), type("zone create harbor"));
        assertEquals(List.of("map-zone.name"), type("zone create Harbor"));
        assertEquals(List.of("map-zone.overlaps"), type("zone create market"));
        m_selection = new Area(100, 0, 200, 0);
        assertEquals(List.of("map-zone.too-large"), type("zone create market"));
        m_selection = new Area(100, 0, 100, 100);
        assertEquals(List.of("map-zone.too-large"), type("zone create market"));
        m_selection = null;
        assertEquals(List.of("map-zone.no-selection"), type("zone create market"));
        assertEquals(List.of("map-zone.unknown"), type("zone resize market"));
        assertEquals(List.of("map-zone.unknown"), type("zone go market"));
        assertEquals(1, m_zones.all().size());
    }

    @Test
    void theLimitsDoNotChangeWhileTheZoneIsRead() throws CommandSyntaxException
    {
        type("zone create harbor");
        m_busy.add("harbor");
        m_selection = HARBOR.grow(5);

        assertEquals(List.of("map-zone.busy"), type("zone resize harbor"));

        assertEquals(HARBOR, m_zones.find("harbor").orElseThrow().area());
    }

    @Test
    void theModeIsNeeded() throws CommandSyntaxException
    {
        type("zone create harbor");
        type("off");

        assertEquals(List.of("build.outside"), type("zone create market"));
        assertEquals(List.of("build.outside"), type("zone resize harbor"));
        assertEquals(List.of("build.outside"), type("zone go harbor"));
        assertEquals(m_server.map(), m_builder.getWorld());
    }

    @Test
    void onlyAReviewerDeletesAZone() throws CommandSyntaxException
    {
        type("zone create harbor");
        assertThrows(CommandSyntaxException.class, () -> type("zone delete harbor"));
        m_builder.addAttachment(m_server.plugin(), HubPermission.MAP_PUBLISH.path(), true);

        assertEquals(List.of("map-zone.deleted"), type("zone delete harbor"));

        assertEquals(List.of("map-zone.created"), type("zone create market"));
    }

    @Test
    void theListIsShownInsideTheMode() throws CommandSyntaxException
    {
        assertEquals(List.of("map-zone.none"), m_commands.run(m_builder, "build"));
        type("zone create harbor");

        List<String> read = m_commands.run(m_builder, "build");

        assertEquals("map-zone.list", read.getFirst());
        assertEquals(2, read.size());
    }

    @Test
    void theBarTellsTheZoneToTheBuildersOnly() throws CommandSyntaxException
    {
        PlayerMock player = m_server.join("Ben");
        m_bar.run();
        assertEquals("map-zone.bar-outside", bar(m_builder));
        type("zone create harbor");
        m_builder.setLocation(m_server.buildWorld().getSpawnLocation().set(0, 64, 0));

        m_bar.run();

        assertEquals("map-zone.bar", bar(m_builder));
        assertEquals(null, player.nextActionBar());
    }

    private static String bar(PlayerMock _player)
    {
        return PlainTextComponentSerializer.plainText().serialize(_player.nextActionBar());
    }
}
