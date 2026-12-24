package fr.byxis.fireland.world.door;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Door;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.MockBukkit;

/**
 * The wall goes from west to east, and the reader is on its south side.
 */
class IronDoorTest
{
    private Block m_wall;
    private Block m_reader;

    @BeforeEach
    void setUp()
    {
        m_wall = MockBukkit.mock().addSimpleWorld("world").getBlockAt(0, 70, 0);
        m_wall.setType(Material.STONE);
        m_reader = m_wall.getRelative(BlockFace.SOUTH);
        m_reader.setType(Material.DEAD_HORN_CORAL_WALL_FAN);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private static Optional<IronDoor> door(Block... _leaves)
    {
        return Optional.of(new IronDoor(Set.of(_leaves)));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void findsASimpleDoorFromEachHalf(int _height)
    {
        Block lower = TestDoors.build(m_wall.getRelative(1, _height, 0), BlockFace.NORTH, Door.Hinge.LEFT);

        assertEquals(door(lower), IronDoor.near(m_reader));
    }

    @Test
    void findsBothLeavesFromTheLeftAndFromTheRight()
    {
        Block left = TestDoors.build(m_wall.getRelative(1, -1, 0), BlockFace.NORTH, Door.Hinge.LEFT);
        Block right = TestDoors.build(m_wall.getRelative(2, -1, 0), BlockFace.NORTH, Door.Hinge.RIGHT);
        Block otherReader = m_wall.getRelative(3, 0, 1);
        otherReader.getRelative(BlockFace.NORTH).setType(Material.STONE);
        otherReader.setType(Material.DEAD_HORN_CORAL_WALL_FAN);

        assertEquals(door(left, right), IronDoor.near(m_reader));
        assertEquals(door(left, right), IronDoor.near(otherReader));
    }

    @Test
    void leavesTheDoorOfTheNextWallClosed()
    {
        Block lower = TestDoors.build(m_wall.getRelative(1, 0, 0), BlockFace.NORTH, Door.Hinge.LEFT);
        TestDoors.build(m_wall.getRelative(2, 0, 0), BlockFace.EAST, Door.Hinge.LEFT);

        assertEquals(door(lower), IronDoor.near(m_reader));
    }

    @Test
    void ignoresTheDoorsThatPlayersOpenByHand()
    {
        m_wall.getRelative(1, 0, 0).setType(Material.OAK_DOOR);

        assertEquals(Optional.empty(), IronDoor.near(m_reader));
    }

    @Test
    void findsNothingWithoutADoor()
    {
        assertEquals(Optional.empty(), IronDoor.near(m_reader));
    }
}
