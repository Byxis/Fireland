package fr.byxis.fireland.hub.landmark;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.util.BoundingBox;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class StandingTest
{
    private static final int FLOOR = 60;

    private World m_world;

    @BeforeEach
    void setUp()
    {
        m_world = MockBukkit.mock().addSimpleWorld("world");
        for (int x = -3; x <= 3; x++)
        {
            for (int z = -3; z <= 3; z++)
            {
                for (int y = FLOOR - 10; y <= FLOOR + 5; y++)
                {
                    m_world.getBlockAt(x, y, z).setType(y == FLOOR ? Material.STONE : Material.AIR);
                }
            }
        }
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private static List<BoundingBox> shapeOf(BlockData _block, Location _corner)
    {
        return switch (_block.getMaterial())
        {
            case STONE -> List.of(new BoundingBox(0, 0, 0, 1, 1, 1));
            case STONE_SLAB -> List.of(new BoundingBox(0, 0, 0, 1, 0.5, 1));
            default -> List.of();
        };
    }

    private boolean canStand(double _x, double _y)
    {
        return new Standing(new Location(m_world, _x, _y, 0.5), StandingTest::shapeOf).test(Blocks.of(m_world));
    }

    @Test
    void aPlayerStandsOnTheGround()
    {
        assertTrue(canStand(0.5, FLOOR + 1));
        assertTrue(canStand(0.5, FLOOR + 3));
    }

    @Test
    void aPlayerIsNotInAWall()
    {
        m_world.getBlockAt(0, FLOOR + 2, 0).setType(Material.STONE);

        assertFalse(canStand(0.5, FLOOR + 1));
        assertFalse(canStand(1.2, FLOOR + 1));
        assertTrue(canStand(1.5, FLOOR + 1));
    }

    @Test
    void aSlabIsAGround()
    {
        m_world.getBlockAt(0, FLOOR + 1, 0).setType(Material.STONE_SLAB);

        assertTrue(canStand(0.5, FLOOR + 1.5));
        assertFalse(canStand(0.5, FLOOR + 1));
    }

    @Test
    void aPlayerDoesNotFallFromTooHigh()
    {
        assertFalse(canStand(0.5, FLOOR + 5));

        m_world.getBlockAt(0, FLOOR + 3, 0).setType(Material.WATER);
        assertTrue(canStand(0.5, FLOOR + 5));
    }

    @Test
    void thePlaceDoesNotChange()
    {
        Location place = new Location(m_world, 1, 2, 3);
        Standing standing = new Standing(place, StandingTest::shapeOf);

        place.setY(100);
        standing.place().setY(100);

        assertEquals(2, standing.place().getY());
    }
}
