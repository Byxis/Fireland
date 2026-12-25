package fr.byxis.fireland.world.respawn;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.common.place.Place;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.core.session.PlayerDataRepository;
import fr.byxis.fireland.core.session.SessionListener;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.world.SafeZoneSettings;
import fr.byxis.fireland.world.TestPlaces;
import fr.byxis.fireland.world.safezone.SafeZoneEnteredEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;

class RespawnListenerTest
{
    private static final int BASE_OF_NEUTRAL = -10;

    private final List<Player> m_gifts = new ArrayList<>();
    private final Logs m_logs = new Logs();
    private ServerMock m_server;
    private Sessions m_sessions;
    private SessionStore<Journey> m_journeys;
    private Side m_side = Side.NEUTRAL;
    private Journey m_stored = Journey.START.welcome();
    private int m_roll;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_server.addSimpleWorld("lobby");
        m_server.addSimpleWorld(TestPlaces.WORLD);
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(m_logs);
        m_sessions = new Sessions(event ->
        {
        }, logger);
        m_journeys = m_sessions.add(new Stored());
        PluginMock plugin = MockBukkit.createMockPlugin();
        m_server.getPluginManager().registerEvents(new SessionListener(m_sessions, TestMessages.create(), logger), plugin);
        m_server.getPluginManager().registerEvents(new RespawnListener(TestPlaces.SETTINGS, m_journeys,
                points(TestPlaces.SETTINGS), m_gifts::add, logger), plugin);
    }

    @AfterEach
    void tearDown()
    {
        m_sessions.close();
        MockBukkit.unmock();
    }

    private RespawnPoints points(SafeZoneSettings _settings)
    {
        return new RespawnPoints(_settings, m_journeys, player -> m_side, size -> m_roll % size);
    }

    private PlayerMock join()
    {
        PlayerMock player = m_server.addPlayer();
        player.setGameMode(GameMode.SURVIVAL);
        return player;
    }

    private void visit(Player _player, String _zone)
    {
        m_server.getPluginManager().callEvent(new SafeZoneEnteredEvent(_player, _zone));
    }

    private double respawn(PlayerMock _player)
    {
        _player.setHealth(0);
        _player.respawn();
        return _player.getLocation().getX();
    }

    @ParameterizedTest
    @CsvSource({"STATE, -20", "OUTCASTS, -30", "NEUTRAL, -10"})
    void comesBackToTheBaseWithoutAnyVisit(Side _side, double _expected)
    {
        m_side = _side;

        assertEquals(_expected, respawn(join()));
    }

    @ParameterizedTest
    @CsvSource({"STATE, safe-zone_harbor, 10", "STATE, safe-zone_fort, 20", "STATE, safe-zone_camp, -20",
        "OUTCASTS, safe-zone_harbor, 10", "OUTCASTS, safe-zone_fort, -30", "OUTCASTS, safe-zone_camp, 30",
        "NEUTRAL, safe-zone_harbor, 10", "NEUTRAL, safe-zone_fort, 20", "NEUTRAL, safe-zone_camp, 30"})
    void comesBackToTheLastZoneExceptTheOneOfTheEnemy(Side _side, String _zone, double _expected)
    {
        m_side = _side;
        PlayerMock player = join();
        visit(player, _zone);

        assertEquals(_expected, respawn(player));
    }

    @Test
    void aDyingPlayerHearsTheirDeath()
    {
        PlayerMock player = join();

        player.setHealth(0);

        player.assertSoundHeard("minecraft:gun.hud.death");
    }

    @Test
    void theLastVisitReplacesTheOneBefore()
    {
        PlayerMock player = join();
        visit(player, TestPlaces.FORT);
        visit(player, TestPlaces.HARBOR);

        assertEquals(10, respawn(player));
    }

    @Test
    void comesBackToTheBaseWhenTheZoneIsRemovedFromTheFile()
    {
        m_stored = new Journey("safe-zone_gone", true);

        assertEquals(BASE_OF_NEUTRAL, respawn(join()));
    }

    @Test
    void aZoneWithoutAnArrivalIsReportedOnceAndForgotten()
    {
        PlayerMock player = join();
        visit(player, TestPlaces.HARBOR);
        visit(player, "safe-zone_new");
        visit(player, "safe-zone_new");

        assertEquals(1, m_logs.m_messages.size());
        assertTrue(m_logs.m_messages.getFirst().contains("safe-zone_new"));
        assertEquals(10, respawn(player));
    }

    @Test
    void comesBackToTheMainWorldWhenTheBaseIsNotLoaded()
    {
        SafeZoneSettings far = new SafeZoneSettings(TestPlaces.SETTINGS.worlds(), TestPlaces.SETTINGS.protection(),
                Map.of(), Map.of(Side.NEUTRAL, new Place("missing", 0, 64, 0, 0, 0)), TestPlaces.SETTINGS.firstJoin());

        assertEquals(m_server.getWorlds().getFirst().getSpawnLocation(), points(far).of(join()));
    }

    @Test
    void aNewPlayerStartsInTheTutorialWithAGift()
    {
        m_server.addSimpleWorld("tutorial");
        m_stored = Journey.START;

        PlayerMock player = join();

        assertEquals(TestPlaces.SETTINGS.firstJoin().find().orElseThrow(), player.getLocation());
        assertEquals(List.of(player), m_gifts);
        assertTrue(m_journeys.find(player.getUniqueId()).orElseThrow().isWelcomed());
    }

    @Test
    void aKnownPlayerStaysWhereTheyWere()
    {
        m_server.addSimpleWorld("tutorial");

        PlayerMock player = join();

        assertEquals("lobby", player.getWorld().getName());
        assertTrue(m_gifts.isEmpty());
    }

    @Test
    void theTutorialWaitsForItsWorld()
    {
        m_stored = Journey.START;

        PlayerMock player = join();

        assertTrue(m_gifts.isEmpty());
        assertEquals(Journey.START, m_journeys.find(player.getUniqueId()).orElseThrow());
    }

    @ParameterizedTest
    @CsvSource({"STATE", "OUTCASTS", "NEUTRAL"})
    void theDrawNeverGivesAZoneOfANation(Side _side)
    {
        m_side = _side;
        PlayerMock player = join();

        for (m_roll = 0; m_roll < TestPlaces.ARRIVALS.size(); m_roll++)
        {
            assertEquals(10, points(TestPlaces.SETTINGS).draw(player).getX());
        }
    }

    @Test
    void theDrawUsesEachOpenZone()
    {
        SafeZoneSettings twoZones = withArrivals(Map.of(TestPlaces.HARBOR, new Arrival(Side.NEUTRAL, TestPlaces.at(10)),
                "safe-zone_mine", new Arrival(Side.NEUTRAL, TestPlaces.at(40))));
        PlayerMock player = join();

        double first = points(twoZones).draw(player).getX();
        m_roll = 1;
        double second = points(twoZones).draw(player).getX();

        assertEquals(50, first + second);
        assertTrue(first != second);
    }

    @Test
    void theDrawGivesTheBaseWithoutAnyOpenZone()
    {
        m_side = Side.STATE;

        assertEquals(-20, points(withArrivals(Map.of())).draw(join()).getX());
    }

    private static SafeZoneSettings withArrivals(Map<String, Arrival> _arrivals)
    {
        return new SafeZoneSettings(TestPlaces.SETTINGS.worlds(), TestPlaces.SETTINGS.protection(), _arrivals,
                TestPlaces.BASES, TestPlaces.SETTINGS.firstJoin());
    }

    @Test
    void theCommandSendsAPlayerAndTellsTheSender()
    {
        PlayerMock staff = join();
        PlayerMock player = join();

        new SafeZoneCommand(new CommandSupport(TestMessages.create(), null), points(TestPlaces.SETTINGS))
                .send(staff, player);

        Location expected = TestPlaces.at(10).find().orElseThrow();
        assertEquals(expected, player.getLocation());
        assertEquals("prefixsafe-zone.sent", PlainTextComponentSerializer.plainText().serialize(staff.nextComponentMessage()));
    }

    private final class Stored implements PlayerDataRepository<Journey>
    {
        @Override
        public Journey load(UUID _uuid)
        {
            return m_stored;
        }

        @Override
        public void save(UUID _uuid, Journey _data)
        {
            m_stored = _data;
        }
    }

    private static final class Logs extends Handler
    {
        private final List<String> m_messages = new ArrayList<>();

        @Override
        public void publish(LogRecord _record)
        {
            m_messages.add(_record.getMessage());
        }

        @Override
        public void flush()
        {
        }

        @Override
        public void close()
        {
        }
    }
}
