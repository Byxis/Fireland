package fr.byxis.fireland.hub.map.border;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.hub.building.BuildServer;
import fr.byxis.fireland.hub.map.Area;
import fr.byxis.fireland.hub.map.MapZone;
import fr.byxis.fireland.hub.map.MapZones;
import fr.byxis.fireland.hub.map.ZoneFiles;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ZoneBordersTest
{
    private static final Area HARBOR = new Area(0, 0, 29, 19);
    private static final int PIECES = 8;

    @TempDir
    private Path m_folder;
    private BuildServer m_server;
    private MapZones m_zones;
    private Area m_sketch;
    private ZoneBorders m_borders;
    private PlayerMock m_builder;

    @BeforeEach
    void setUp()
    {
        m_server = new BuildServer();
        m_zones = new MapZones(new ZoneFiles(m_folder));
        m_zones.put(new MapZone("harbor", HARBOR));
        m_borders = new ZoneBorders(m_server.plugin(), m_server.mode(), m_zones, player -> Optional.ofNullable(m_sketch),
                this::paint);
        for (int x = -1; x <= 2; x++)
        {
            m_server.buildWorld().loadChunk(x, 0);
            m_server.buildWorld().loadChunk(x, 1);
        }
        m_builder = m_server.join("Anna");
        m_server.mode().enter(m_builder);
        m_builder.setLocation(m_server.buildWorld().getSpawnLocation().set(5, 64, 5));
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private Collection<Entity> paint(Player _player, BorderShape _shape)
    {
        return List.of(m_server.buildWorld().spawnEntity(_player.getLocation(), EntityType.ARMOR_STAND));
    }

    private List<Entity> drawn()
    {
        m_borders.run();
        return m_server.buildWorld().getEntities().stream().filter(entity -> entity.getType() == EntityType.ARMOR_STAND).toList();
    }

    @Test
    void theBordersStayWhileNothingChanges()
    {
        List<Entity> first = drawn();

        assertEquals(PIECES, first.size());
        assertEquals(first, drawn());
    }

    @Test
    void anotherStateIsDrawnAgain()
    {
        List<Entity> first = drawn();
        m_zones.put(new MapZone("harbor", HARBOR).submit("Anna"));

        List<Entity> second = drawn();

        assertEquals(PIECES, second.size());
        assertTrue(second.stream().noneMatch(first::contains));
    }

    @Test
    void aBuilderHidesThemButStillSeesTheirCorners()
    {
        m_borders.toggle(m_builder);
        assertFalse(m_borders.isShown(m_builder));
        assertEquals(0, drawn().size());
        m_sketch = new Area(2, 2, 9, 9);
        assertEquals(PIECES, drawn().size());
        m_sketch = null;

        m_borders.toggle(m_builder);

        assertEquals(PIECES, drawn().size());
    }

    @Test
    void nothingIsLeftBehindAPlayer()
    {
        m_server.join("Ben");
        drawn();
        m_server.mode().leave(m_builder);
        assertEquals(0, drawn().size());
        m_server.mode().enter(m_builder);
        m_builder.setLocation(m_server.buildWorld().getSpawnLocation().set(5, 64, 5));
        assertEquals(PIECES, drawn().size());

        m_borders.forget(m_builder);

        assertEquals(0, m_server.buildWorld().getEntities().stream()
                .filter(entity -> entity.getType() == EntityType.ARMOR_STAND).count());
    }

    @Test
    void aFarCornerDoesNotLoadTheWorld()
    {
        m_zones.put(new MapZone("harbor", new Area(0, 0, 250, 19)));

        drawn();

        assertFalse(m_server.buildWorld().isChunkLoaded(15, 0));
    }
}
