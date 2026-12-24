package fr.byxis.fireland.faction.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.faction.FactionColor;
import fr.byxis.fireland.faction.FactionPermission;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Directional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ZoneFlagTest
{
    @TempDir
    private Path m_folder;

    private ZoneServer m_server;
    private PlayerMock m_wolf;
    private Block m_center;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new ZoneServer(m_folder);
        m_wolf = m_server.lead("Anna", "Loups");
        m_center = m_server.center().getBlock();
        for (int x = -3; x <= 3; x++)
        {
            for (int z = -3; z <= 3; z++)
            {
                m_center.getRelative(x, 0, z).getChunk().load();
                m_center.getRelative(x, 0, z).setType(Material.WHITE_STAINED_GLASS);
                m_center.getRelative(x, -1, z).setType(Material.WHITE_WOOL);
            }
        }
        m_center.getRelative(2, 0, 0).setType(Material.STONE);
        Directional banner = (Directional) Material.WHITE_WALL_BANNER.createBlockData();
        banner.setFacing(BlockFace.EAST);
        m_center.getRelative(1, 6, 1).setBlockData(banner);
        m_server.economy().allow(m_wolf, FactionPermission.COLOR);
        m_server.factions().actions().recolor(m_wolf, FactionColor.GOLD);
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    @Test
    void theGroundFillsWithThePoints()
    {
        assertEquals(0, countPainted());
        m_server.move(m_wolf, 0);
        m_server.play(Duration.ofMinutes(2).plusSeconds(15));
        assertEquals(24, countPainted());
        assertEquals(Material.ORANGE_WOOL, m_center.getRelative(1, -1, 1).getType());
        assertEquals(Material.WHITE_WALL_BANNER, m_center.getRelative(1, 6, 1).getType());
    }

    @Test
    void anOwnedZoneHasTheColorOfItsOwner()
    {
        m_server.own(m_wolf);
        m_server.play(Duration.ofSeconds(1));
        assertEquals(47, countPainted());
        assertEquals(Material.STONE, m_center.getRelative(2, 0, 0).getType());
        Block banner = m_center.getRelative(1, 6, 1);
        assertEquals(Material.ORANGE_WALL_BANNER, banner.getType());
        assertEquals(BlockFace.EAST, ((Directional) banner.getBlockData()).getFacing());

        m_server.file().remove(ZoneServer.HARBOR);
        m_server.play(Duration.ofSeconds(1));
        assertEquals(0, countPainted());
        assertEquals(Material.WHITE_WALL_BANNER, banner.getType());
    }

    private int countPainted()
    {
        int painted = 0;
        for (int x = -3; x <= 3; x++)
        {
            for (int z = -3; z <= 3; z++)
            {
                if (m_center.getRelative(x, 0, z).getType() == Material.ORANGE_STAINED_GLASS)
                {
                    painted++;
                }
            }
        }
        return painted;
    }
}
