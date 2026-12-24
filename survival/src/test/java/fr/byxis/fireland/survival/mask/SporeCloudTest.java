package fr.byxis.fireland.survival.mask;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;

class SporeCloudTest
{
    private static final int FEET = 60;

    private World m_world;
    private SporeCloud m_cloud;

    @BeforeEach
    void setUp()
    {
        m_world = MockBukkit.mock().addSimpleWorld("world");
        m_cloud = new SporeCloud();
        for (int x = -2; x <= 1; x++)
        {
            for (int z = -2; z <= 1; z++)
            {
                m_world.loadChunk(x, z);
            }
        }
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void place(Material _block, int _x, int _y, int _z)
    {
        m_world.getBlockAt(_x, FEET + _y, _z).setType(_block);
    }

    private void placeRoof(int _y)
    {
        for (int x = -1; x <= 1; x++)
        {
            for (int z = -1; z <= 1; z++)
            {
                place(Material.STONE, x, _y, z);
            }
        }
    }

    private boolean isInSpores()
    {
        return m_cloud.contains(new Location(m_world, 0.5, FEET, 0.5));
    }

    @ParameterizedTest
    @CsvSource({"10, 20, 10, true", "-10, 0, -10, true", "11, 5, 0, false", "0, 21, 0, false", "0, -1, 3, false"})
    void reachesTenBlocksAroundAndTwentyBelow(int _x, int _y, int _z, boolean _isReached)
    {
        place(Material.SPORE_BLOSSOM, _x, _y, _z);

        assertEquals(_isReached, isInSpores());
    }

    @Test
    void aClosedRoofStopsTheSpores()
    {
        place(Material.SPORE_BLOSSOM, 5, 10, 0);
        placeRoof(3);
        assertFalse(isInSpores());

        place(Material.AIR, 1, 3, 1);

        assertTrue(isInSpores());
    }

    @Test
    void aBlossomUnderTheSameRoofIsBreathed()
    {
        place(Material.SPORE_BLOSSOM, 5, 3, 0);
        placeRoof(4);

        assertTrue(isInSpores());
    }

    @Test
    void theAirOfACaveIsNotARoof()
    {
        place(Material.SPORE_BLOSSOM, 5, 10, 0);
        for (int x = -1; x <= 1; x++)
        {
            for (int z = -1; z <= 1; z++)
            {
                place(Material.CAVE_AIR, x, 3, z);
            }
        }

        assertTrue(isInSpores());
    }
}
