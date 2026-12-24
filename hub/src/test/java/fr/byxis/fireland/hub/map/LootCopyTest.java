package fr.byxis.fireland.hub.map;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.hub.building.BuildServer;
import fr.byxis.fireland.hub.landmark.LootLink;
import java.nio.file.Path;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LootCopyTest
{
    private static final Area ZONE = new Area(0, 0, 20, 20);
    private static final LootLink FOOD = new LootLink(1, 64, 1, "food");
    private static final LootLink WEAPONS = new LootLink(1, 64, 1, "heavy weapons");
    private static final LootLink HOUSE = new LootLink(5, 64, 5, "house");
    private static final LootLink OUTSIDE = new LootLink(30, 64, 5, "house");

    private final FakeLoot m_links = new FakeLoot();
    private final LootCopy m_copy = new LootCopy(m_links);
    @TempDir
    private Path m_folder;
    private BuildServer m_server;
    private World m_map;

    @BeforeEach
    void setUp()
    {
        m_server = new BuildServer();
        m_map = m_server.map();
        chest(FOOD, Material.CHEST);
        chest(HOUSE, Material.CHEST);
        m_links.change("world", Set.of(FOOD, OUTSIDE), Set.of());
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void chest(LootLink _link, Material _type)
    {
        m_map.getBlockAt(_link.x(), _link.y(), _link.z()).setType(_type);
    }

    @Test
    void theLinksGoThroughTheFile()
    {
        Path blocks = m_folder.resolve("harbor.schem");
        assertEquals(Set.of(), LootCopy.read(blocks));

        LootCopy.write(blocks, Set.of(WEAPONS, HOUSE));

        assertEquals(Set.of(WEAPONS, HOUSE), LootCopy.read(blocks));
    }

    @Test
    void anUpdateAddsLinksAndKeepsTheOtherOnes()
    {
        m_copy.write(m_map, ZONE, Set.of(HOUSE), false);

        assertEquals(Set.of(FOOD, HOUSE, OUTSIDE), m_links.in("world"));
    }

    @Test
    void theBuildersCanChangeTheTableOfAChest()
    {
        m_copy.write(m_map, ZONE, Set.of(WEAPONS), false);

        assertEquals(Set.of(WEAPONS, OUTSIDE), m_links.in("world"));
    }

    @Test
    void aChestThatIsGoneLosesItsLink()
    {
        chest(FOOD, Material.STONE);
        chest(HOUSE, Material.STONE);

        m_copy.write(m_map, ZONE, Set.of(HOUSE), false);

        assertEquals(Set.of(OUTSIDE), m_links.in("world"));
    }

    @Test
    void anUndoGivesExactlyTheOldLinks()
    {
        m_copy.write(m_map, ZONE, Set.of(HOUSE), true);

        assertEquals(Set.of(HOUSE, OUTSIDE), m_links.in("world"));
        assertEquals(Set.of(HOUSE), m_copy.in(m_map, ZONE));
    }

    @Test
    void nothingIsWrittenWithoutADifference()
    {
        int before = m_links.changes();

        m_copy.write(m_map, ZONE, Set.of(FOOD), true);

        assertEquals(before, m_links.changes());
    }
}
