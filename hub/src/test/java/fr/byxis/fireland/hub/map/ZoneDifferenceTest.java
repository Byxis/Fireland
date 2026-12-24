package fr.byxis.fireland.hub.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.hub.building.BuildServer;
import java.time.Duration;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ZoneDifferenceTest
{
    private static final Area ZONE = new Area(2, 2, 10, 10);

    private BuildServer m_server;

    @BeforeEach
    void setUp()
    {
        m_server = new BuildServer();
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private ZoneDifference compare()
    {
        return ZoneDifference.between(snapshot(m_server.buildWorld()), snapshot(m_server.map()),
                m_server.map().getMinHeight(), m_server.map().getMaxHeight(), new Area(0, 0, 15, 15), ZONE);
    }

    private static ChunkSnapshot snapshot(World _world)
    {
        return _world.getChunkAt(0, 0).getChunkSnapshot(false, false, false);
    }

    @Test
    void countsWhatChangedInsideAndAround()
    {
        assertEquals(ZoneDifference.NONE, compare());
        m_server.buildWorld().getBlockAt(2, 100, 2).setType(Material.STONE);
        m_server.buildWorld().getBlockAt(10, 3, 10).setType(Material.STONE);
        m_server.map().getBlockAt(5, m_server.map().getMaxHeight() - 1, 5).setType(Material.STONE);
        m_server.buildWorld().getBlockAt(11, 100, 10).setType(Material.STONE);
        m_server.buildWorld().getBlockAt(8, 90, 8).setType(Material.GLASS);
        m_server.map().getBlockAt(8, 90, 8).setType(Material.GLASS);

        assertEquals(new ZoneDifference(3, 1), compare());
        assertEquals(new ZoneDifference(6, 2), compare().plus(compare()));
    }

    @Test
    void onlyTheDecorIsCopied()
    {
        WorldCopy worker = new WorldCopy(m_server.plugin(), Duration.ZERO);
        Entity stand = m_server.buildWorld().spawn(m_server.buildWorld().getSpawnLocation(), ArmorStand.class);
        assertTrue(worker.isDecoration(stand));
        stand.getPersistentDataContainer().set(new NamespacedKey("other", "mark"), PersistentDataType.BOOLEAN, true);
        assertTrue(worker.isDecoration(stand));

        stand.getPersistentDataContainer().set(new NamespacedKey(m_server.plugin(), "mark"), PersistentDataType.BOOLEAN, true);

        assertFalse(worker.isDecoration(stand));
        assertFalse(worker.isDecoration(m_server.buildWorld().spawn(m_server.buildWorld().getSpawnLocation(), Villager.class)));
    }
}
