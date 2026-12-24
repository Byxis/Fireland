package fr.byxis.fireland.world.door;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Door;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class DoorsTest
{
    private static final int SECONDS = 10;
    private static final long OPEN_TICKS = SECONDS * Doors.TICKS_PER_SECOND;

    private ServerMock m_server;
    private Plugin m_plugin;
    private Block m_left;
    private Block m_right;
    private Block m_reader;
    private IronDoor m_door;
    private Doors m_doors;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_reader = m_server.addSimpleWorld("world").getBlockAt(0, 70, 1);
        m_left = TestDoors.build(m_reader.getRelative(1, 0, -1), BlockFace.NORTH, Door.Hinge.LEFT);
        m_right = TestDoors.build(m_reader.getRelative(2, 0, -1), BlockFace.NORTH, Door.Hinge.RIGHT);
        m_door = new IronDoor(Set.of(m_left, m_right));
        m_plugin = MockBukkit.createMockPlugin();
        m_doors = new Doors(m_plugin);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void waitFor(long _ticks)
    {
        m_server.getScheduler().performTicks(_ticks);
    }

    private boolean isOpen()
    {
        assertEquals(TestDoors.isOpen(m_left), TestDoors.isOpen(m_right));
        return TestDoors.isOpen(m_left);
    }

    private void open(int _seconds)
    {
        m_doors.open(m_door, _seconds, m_reader);
    }

    @Test
    void opensAfterAMomentThenCloses()
    {
        open(SECONDS);

        waitFor(Doors.OPENING_TICKS - 1);
        assertFalse(isOpen());
        waitFor(1);
        assertTrue(isOpen());
        waitFor(OPEN_TICKS - 1);
        assertTrue(isOpen());
        waitFor(1);
        assertFalse(isOpen());
    }

    @Test
    void aSecondUseStartsTheTimeAgain()
    {
        open(SECONDS);
        waitFor(Doors.OPENING_TICKS + OPEN_TICKS / 2);

        open(SECONDS);
        waitFor(Doors.OPENING_TICKS + OPEN_TICKS - 1);
        assertTrue(isOpen());
        waitFor(1);
        assertFalse(isOpen());
    }

    @Test
    void aShortOpeningDoesNotCloseALongOne()
    {
        open(SECONDS);
        waitFor(Doors.OPENING_TICKS);

        open(2);
        waitFor(OPEN_TICKS - 1);
        assertTrue(isOpen());
        waitFor(1);
        assertFalse(isOpen());
    }

    @Test
    void onlyTheFirstClickCountsBeforeTheOpening()
    {
        open(2);
        waitFor(Doors.OPENING_TICKS - 1);

        open(SECONDS);
        waitFor(1 + 2 * Doors.TICKS_PER_SECOND);

        assertFalse(isOpen());
        waitFor(Doors.OPENING_TICKS);
        assertFalse(isOpen());
    }

    @Test
    void doesNotPutABrokenDoorBack()
    {
        open(SECONDS);
        waitFor(Doors.OPENING_TICKS);
        m_right.getRelative(BlockFace.UP).setType(Material.AIR);
        m_right.setType(Material.AIR);

        waitFor(OPEN_TICKS);

        assertEquals(Material.AIR, m_right.getType());
        assertFalse(TestDoors.isOpen(m_left));
    }

    @Test
    void closesEveryDoorWhenTheServerStops()
    {
        open(SECONDS);
        waitFor(Doors.OPENING_TICKS);

        m_doors.closeAll();

        assertFalse(isOpen());
    }

    @Test
    void closesADoorSavedOpenBeforeACrash()
    {
        open(SECONDS);
        waitFor(Doors.OPENING_TICKS);
        m_server.getScheduler().cancelTasks(m_plugin);

        new Doors(m_plugin).closeForgotten(m_left.getChunk());

        assertFalse(isOpen());
    }

    @Test
    void aChunkThatLoadsAgainKeepsItsOpenDoors()
    {
        open(SECONDS);
        waitFor(Doors.OPENING_TICKS);

        m_doors.closeForgotten(m_left.getChunk());

        assertTrue(isOpen());
    }

    @Test
    void forgetsADoorOnceItIsClosed()
    {
        open(SECONDS);
        waitFor(Doors.OPENING_TICKS + OPEN_TICKS);

        assertTrue(m_left.getChunk().getPersistentDataContainer().isEmpty());
    }
}
