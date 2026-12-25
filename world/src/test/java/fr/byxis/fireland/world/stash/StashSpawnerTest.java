package fr.byxis.fireland.world.stash;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.world.StashSettings;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;
import org.bukkit.Location;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class StashSpawnerTest
{
    private static final int GROUND = 3;
    private static final StashSettings SETTINGS = new StashSettings(Map.of("world", new StashArea(2, 1000)), 100, 64,
            Set.of(Material.GRASS_BLOCK, Material.SAND), "shovel", 20, 6, 0, Duration.ofDays(3), Duration.ofDays(5),
            List.of(), List.of());

    private final Stashes m_stashes = new MemoryStashes().open();
    private ServerMock m_server;
    private WorldMock m_world;
    private StashSpawner m_spawner;
    private boolean m_isSafeZone;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_world = new WorldMock(Material.GRASS_BLOCK, GROUND);
        m_world.setName("world");
        m_server.addWorld(m_world);
        m_spawner = new StashSpawner(MockBukkit.createMockPlugin(), SETTINGS, m_stashes,
                new StashGround(SETTINGS.ground(), place -> m_isSafeZone), RandomGenerator.getDefault());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void appearsOnTheGround()
    {
        m_spawner.tryAt(m_world, 8, 8);

        assertEquals(Set.of(new StashPlace("world", 8, GROUND, 8)), m_stashes.all());
    }

    @Test
    void appearsOnAGentleSlope()
    {
        m_world.getBlockAt(10, GROUND + 1, 8).setType(Material.SAND);

        m_spawner.tryAt(m_world, 8, 8);

        assertEquals(1, m_stashes.all().size());
    }

    @ParameterizedTest
    @CsvSource({"8, 3, 8, STONE", "10, 3, 10, STONE_BRICKS", "6, 4, 8, OAK_PLANKS", "8, 4, 8, SHORT_GRASS", "8, 9, 8, GRASS_BLOCK"})
    void refusesWhatIsNotNature(int _x, int _y, int _z, Material _block)
    {
        m_world.getBlockAt(_x, _y, _z).setType(_block);

        m_spawner.tryAt(m_world, 8, 8);

        assertEquals(Set.of(), m_stashes.all());
    }

    @Test
    void refusesASafeZone()
    {
        m_isSafeZone = true;

        m_spawner.tryAt(m_world, 8, 8);

        assertEquals(Set.of(), m_stashes.all());
    }

    @ParameterizedTest
    @CsvSource({"63, 0", "64, 1"})
    void staysFarFromThePlayers(int _distance, int _expected)
    {
        m_server.addPlayer().teleport(new Location(m_world, 8 + _distance, GROUND + 1, 8));

        m_spawner.tryAt(m_world, 8, 8);

        assertEquals(_expected, m_stashes.all().size());
    }

    @ParameterizedTest
    @CsvSource({"99, 1", "100, 2"})
    void staysFarFromTheOthers(int _distance, int _expected)
    {
        m_spawner.tryAt(m_world, 8, 8);
        m_spawner.tryAt(m_world, 8 + _distance, 8);

        assertEquals(_expected, m_stashes.all().size());
    }

    @Test
    void stopsAtTheNumberOfTheFile()
    {
        for (int i = 0; i < 5; i++)
        {
            m_spawner.tryAt(m_world, 8 + i * 160, 8);
        }

        assertEquals(2, m_stashes.all().size());
    }

    @ParameterizedTest
    @CsvSource({"0, 2", "8, 8", "15, 13", "16, 18", "-1, -3", "-16, -14", "-2990, -2990"})
    void keepsTheBlocksAroundInOneChunk(int _position, int _expected)
    {
        assertEquals(_expected, StashSpawner.insideChunk(_position));
    }
}
