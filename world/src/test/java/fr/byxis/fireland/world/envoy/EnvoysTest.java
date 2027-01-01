package fr.byxis.fireland.world.envoy;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.common.place.BlockPlace;
import fr.byxis.fireland.common.task.Background;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.items.ItemProvider;
import fr.byxis.fireland.world.EnvoySettings;
import fr.byxis.fireland.world.stash.Find;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class EnvoysTest
{
    private static final BlockPlace PLACE = new BlockPlace("world", 2, 10, 2);

    @TempDir
    private Path m_folder;

    private final MemoryEnvoyStore m_store = new MemoryEnvoyStore();
    private final List<String> m_commands = new ArrayList<>();
    private Instant m_now = Instant.parse("2027-01-01T12:00:00Z");
    private int m_saves;
    private int m_level = 10;
    private ServerMock m_server;
    private WorldMock m_world;
    private Envoys m_envoys;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_world = m_server.addSimpleWorld("world");
        m_world.loadChunk(0, 0);
        m_envoys = create();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void appearsOnItsPlaceAndIsSavedAtOnce()
    {
        assertTrue(m_envoys.start(EnvoyKind.DAILY));
        land();

        assertTrue(m_envoys.isCrate(PLACE));
        assertEquals(Material.WARPED_ROOTS, m_world.getBlockAt(2, 10, 2).getType());
        assertTrue(m_store.find().isPresent());
    }

    @Test
    void cannotBeOpenedWhileItFalls()
    {
        m_envoys.start(EnvoyKind.DAILY);

        m_envoys.open(m_server.addPlayer("Early"));

        assertEquals(List.of(), m_commands);
        assertEquals(Material.AIR, m_world.getBlockAt(2, 10, 2).getType());
    }

    @Test
    void refusesAPlayerBelowTheLevel()
    {
        m_envoys.start(EnvoyKind.DAILY);
        land();
        m_level = 9;

        m_envoys.open(m_server.addPlayer("Newcomer"));

        assertEquals(List.of(), m_commands);
    }

    @Test
    void rewardsOnlyTheFirstPlayerAndSavesAtOnce()
    {
        m_envoys.start(EnvoyKind.DAILY);
        land();
        PlayerMock first = m_server.addPlayer("First");

        m_envoys.open(first);
        m_envoys.open(m_server.addPlayer("Second"));

        assertEquals(List.of("tokens give First 5"), m_commands);
        assertEquals(1, m_saves);
    }

    @Test
    void disappearsAfterItsTime()
    {
        m_envoys.start(EnvoyKind.DAILY);
        land();

        m_now = m_now.plus(Duration.ofMinutes(15));
        m_envoys.tick();
        m_envoys.save();

        assertFalse(m_envoys.isCrate(PLACE));
        assertEquals(Material.AIR, m_world.getBlockAt(2, 10, 2).getType());
        assertEquals(Optional.empty(), m_store.find());
    }

    @Test
    void disappearsWhenEmptied()
    {
        m_envoys.start(EnvoyKind.DAILY);
        land();
        PlayerMock player = m_server.addPlayer("First");
        m_envoys.open(player);

        player.getOpenInventory().getTopInventory().clear();
        m_envoys.tick();

        assertFalse(m_envoys.isCrate(PLACE));
    }

    @Test
    void comesBackAfterARestartWithWhatItHeld()
    {
        m_envoys.start(EnvoyKind.DAILY);
        land();
        PlayerMock first = m_server.addPlayer("First");
        m_envoys.open(first);
        ItemStack[] held = first.getOpenInventory().getTopInventory().getContents();
        m_envoys.stop();

        Envoys restarted = create();
        restarted.load();
        PlayerMock second = m_server.addPlayer("Second");
        restarted.open(second);

        assertArrayEquals(held, second.getOpenInventory().getTopInventory().getContents());
        assertEquals(List.of("tokens give First 5"), m_commands);
    }

    private void land()
    {
        m_now = m_now.plus(Envoys.FALL);
        m_envoys.tick();
    }

    private Envoys create()
    {
        EnvoyPlaces places = EnvoyPlaces.load(m_folder);
        places.add(PLACE);
        EnvoyLoot loot = new EnvoyLoot(List.of("tokens give %player% 5"), 3,
                List.of(new Find("marble", 100, Map.of("marble", 2))), 0, List.of());
        EnvoySettings settings = new EnvoySettings(LocalTime.of(20, 0), List.of(), Duration.ofMinutes(15), 10,
                Material.WARPED_ROOTS, Map.of(EnvoyKind.DAILY, loot, EnvoyKind.SATURDAY, loot, EnvoyKind.AMMO, loot));
        ItemProvider provider = new ItemProvider()
        {
            @Override
            public Optional<ItemStack> create(String _id)
            {
                return Optional.of(new ItemStack(Material.CLAY_BALL));
            }

            @Override
            public Optional<String> identify(ItemStack _item)
            {
                return Optional.empty();
            }
        };
        ItemCatalog items = new ItemCatalog(Map.of("marble", ItemCategory.JUNK), List.of(provider));
        Background now = new Background(Runnable::run, Runnable::run, Logger.getLogger("test"));
        return new Envoys(settings, places, new Envoys.Dependencies(m_server, items, TestMessages.create(), m_store, now,
                () -> m_now, new Random(1), player -> m_level, m_commands::add, () -> m_saves++,
                Logger.getLogger("test")));
    }
}
