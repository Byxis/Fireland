package fr.byxis.fireland.analytics.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.tree.CommandNode;
import fr.byxis.fireland.analytics.AnalyticsPermission;
import fr.byxis.fireland.analytics.AnalyticsSchema;
import fr.byxis.fireland.analytics.fact.FactRecorder;
import fr.byxis.fireland.analytics.fact.FactRepository;
import fr.byxis.fireland.analytics.fact.FactType;
import fr.byxis.fireland.analytics.fact.Facts;
import fr.byxis.fireland.analytics.fact.PlayerFactType;
import fr.byxis.fireland.analytics.map.MapArea;
import fr.byxis.fireland.analytics.map.MapImages;
import fr.byxis.fireland.analytics.map.MapScanner;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class StatsCommandTest
{
    private static final String MAP = "map_world_surface.png";
    private static final String OTHER_TYPE = "TYPE_OF_ANOTHER_MODULE";
    private static final List<String> FACT_TYPES = Stream.concat(
            Stream.of(PlayerFactType.values()).map(FactType::name), Stream.of(OTHER_TYPE)).toList();

    @TempDir
    private Path m_folder;

    private final CommandDispatcher<CommandSourceStack> m_dispatcher = new CommandDispatcher<>();
    private Plugin m_plugin;
    private PlayerMock m_player;
    private CommandSourceStack m_source;
    private Database m_database;
    private FactRecorder m_recorder;
    private MapImages m_images;
    private MapArea m_area = new MapArea(-50, 50, -50, 50, 1);

    @BeforeEach
    void setUp() throws SQLException
    {
        ServerMock server = MockBukkit.mock();
        server.addSimpleWorld("world");
        m_plugin = MockBukkit.createMockPlugin();
        m_player = server.addPlayer();
        m_source = (CommandSourceStack) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {CommandSourceStack.class}, (proxy, method, arguments) -> m_player);

        m_database = TestDatabase.create();
        Logger logger = Logger.getLogger("test");
        AnalyticsSchema.migrate(new MigrationRunner(m_database, logger));
        FactRepository repository = new FactRepository(m_database);
        m_recorder = new FactRecorder(repository::insertAll, 100, logger);
        m_images = new MapImages(m_folder);

        CommandSupport support = new CommandSupport(TestMessages.create(), Runnable::run, Runnable::run, logger,
                FACT_TYPES);
        Clock clock = Clock.fixed(Facts.NOW, ZoneOffset.UTC);
        MapArguments arguments = new MapArguments(support, this::area);
        m_dispatcher.getRoot().addChild(new StatsCommand(
                new FactCommands(support, m_recorder, repository, clock),
                new MapCommands(support, arguments, new MapScanner(m_plugin, m_images), m_images),
                new HeatmapCommands(support, arguments, repository, m_images, clock)).build());
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
        MockBukkit.unmock();
    }

    private MapArea area()
    {
        if (m_area == null)
        {
            throw new IllegalArgumentException("wrong settings");
        }
        return m_area;
    }

    private void allow(AnalyticsPermission... _permissions)
    {
        for (AnalyticsPermission permission : _permissions)
        {
            m_player.addAttachment(m_plugin, permission.path(), true);
        }
    }

    private List<String> run(String _command) throws CommandSyntaxException
    {
        m_dispatcher.execute(_command, m_source);
        List<String> received = new ArrayList<>();
        for (Component message = m_player.nextComponentMessage(); message != null; message = m_player.nextComponentMessage())
        {
            received.add(PlainTextComponentSerializer.plainText().serialize(message).replaceFirst("^prefix", ""));
        }
        return received;
    }

    private List<String> allowedSubcommands()
    {
        return m_dispatcher.getRoot().getChild("stats").getChildren().stream()
                .filter(node -> node.canUse(m_source))
                .map(CommandNode::getName).sorted().toList();
    }

    private List<String> suggest(String _command)
    {
        return m_dispatcher.getCompletionSuggestions(m_dispatcher.parse(_command, m_source)).join().getList().stream()
                .map(Suggestion::getText).toList();
    }

    private void drawMap(int _side) throws IOException
    {
        m_images.write(MAP, new BufferedImage(_side, _side, BufferedImage.TYPE_INT_RGB));
    }

    @Test
    void showsNothingWithoutPermission()
    {
        assertThrows(CommandSyntaxException.class, () -> run("stats count"));
        assertEquals(List.of(), allowedSubcommands());
    }

    @Test
    void separatesTheStatisticsFromTheMaps()
    {
        allow(AnalyticsPermission.VIEW);
        assertEquals(List.of("count", "flush", "top"), allowedSubcommands());
        assertThrows(CommandSyntaxException.class, () -> run("stats heatmap world surface ALL"));
    }

    @Test
    void offersTheMapsWithTheirPermission()
    {
        allow(AnalyticsPermission.MAP);
        assertEquals(List.of("heatmap", "scan", "test", "upscale"), allowedSubcommands());
        assertEquals(List.of("world"), suggest("stats heatmap "));
        assertEquals(Stream.concat(Stream.of("ALL"), FACT_TYPES.stream()).sorted().toList(),
                suggest("stats heatmap world surface "));
        assertEquals(List.of("DEATH"), suggest("stats heatmap world surface d"));
        assertEquals(List.of(OTHER_TYPE), suggest("stats heatmap world surface t"));
    }

    @Test
    void countsAndWritesTheFacts() throws CommandSyntaxException
    {
        allow(AnalyticsPermission.VIEW);
        m_recorder.record(Facts.death(Facts.ANNA, "fall"));

        assertEquals(List.of("stats.count.title", "stats.no-data", "stats.count.pending"), run("stats count"));
        assertEquals(List.of("stats.flush.done"), run("stats flush"));
        assertEquals(List.of("stats.count.title", "stats.count.line"), run("stats count 7"));
        assertThrows(CommandSyntaxException.class, () -> run("stats count 0"));
        assertThrows(CommandSyntaxException.class, () -> run("stats count many"));
    }

    @Test
    void ranksTheFactsOfAType() throws CommandSyntaxException
    {
        allow(AnalyticsPermission.VIEW);
        m_recorder.record(Facts.death(Facts.ANNA, "fall"));
        m_recorder.record(Facts.death(Facts.ANNA, null));
        m_recorder.flush();

        assertEquals(List.of("stats.top.title", "stats.top.line", "stats.top.line"), run("stats top death"));
        assertEquals(List.of("stats.top.title", "stats.no-data"), run("stats top DEATH 7 5.0"));
        assertEquals(List.of("stats.top.title", "stats.no-data"), run("stats top " + OTHER_TYPE.toLowerCase(Locale.ROOT)));
        assertEquals(List.of("stats.unknown.type"), run("stats top SALE"));
    }

    @Test
    void tellsWhenTheDatabaseDoesNotAnswer() throws CommandSyntaxException
    {
        allow(AnalyticsPermission.VIEW);
        m_recorder.record(Facts.death(Facts.ANNA, "fall"));
        m_database.close();

        assertEquals(List.of("stats.failed"), run("stats count"));
        assertEquals(List.of("stats.failed"), run("stats flush"));
        assertEquals(1, m_recorder.pending());
    }

    @Test
    void drawsAHeatmapOverAScannedMap() throws CommandSyntaxException, IOException
    {
        allow(AnalyticsPermission.MAP);
        assertEquals(List.of("stats.map.missing"), run("stats heatmap world surface ALL"));

        drawMap(100);
        assertEquals(List.of("stats.heatmap.started", "stats.heatmap.done"), run("stats heatmap world surface ALL 7"));
        assertTrue(m_images.exists("heatmap_world_surface_all.png"));
        assertEquals(List.of("stats.heatmap.started", "stats.heatmap.done"), run("stats heatmap world surface death"));
        assertTrue(m_images.exists("heatmap_world_surface_death.png"));

        drawMap(101);
        assertEquals(List.of("stats.heatmap.started", "stats.map.outdated"), run("stats heatmap world surface ALL"));
    }

    @Test
    void refusesEachWrongArgumentOfAMap() throws CommandSyntaxException
    {
        allow(AnalyticsPermission.MAP);

        assertEquals(List.of("stats.unknown.world"), run("stats heatmap moon surface ALL"));
        assertEquals(List.of("stats.unknown.layer"), run("stats heatmap world .. ALL"));
        assertEquals(List.of("stats.unknown.type"), run("stats heatmap world surface SALE"));
        assertThrows(CommandSyntaxException.class, () -> run("stats heatmap world ../../secret ALL"));
        assertEquals(List.of("stats.scan.heights"), run("stats scan world surface 10 9"));
        assertEquals(List.of("stats.unknown.world"), run("stats scan moon surface 0 10"));
        assertEquals(List.of("stats.unknown.layer"), run("stats upscale world a.b x2"));
        assertThrows(CommandSyntaxException.class, () -> run("stats upscale world surface x3"));
        assertThrows(CommandSyntaxException.class, () -> run("stats test world surface 1001"));
    }

    @Test
    void refusesWrongMapSettings() throws CommandSyntaxException
    {
        allow(AnalyticsPermission.MAP);
        m_area = null;

        assertEquals(List.of("stats.map.settings-invalid"), run("stats scan world surface 0 100"));
    }

    @Test
    void refusesAScanThatIsTooLarge() throws CommandSyntaxException
    {
        allow(AnalyticsPermission.MAP);
        m_area = new MapArea(0, MapArea.MAX_IMAGE_SIDE, 0, 10, 1);
        assertEquals(List.of("stats.scan.too-large"), run("stats scan world surface 0 10 x2"));
    }

    @Test
    void enlargesAMap() throws CommandSyntaxException, IOException
    {
        allow(AnalyticsPermission.MAP);
        assertEquals(List.of("stats.map.missing"), run("stats upscale world surface x2"));

        drawMap(100);
        assertEquals(List.of("stats.upscale.started", "stats.upscale.done"), run("stats upscale world surface x4"));
        assertEquals(400, m_images.read("map_world_surface_x4.png").getWidth());
    }
}
