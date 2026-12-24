package fr.byxis.fireland.world.stash;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Location;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class StashesTest
{
    private static final StashPlace NEAR = new StashPlace("world", 10, 64, 10);
    private static final StashPlace FAR = new StashPlace("world", 500, 64, 10);

    private final MemoryStashes m_stored = new MemoryStashes();
    private final Stashes m_stashes = m_stored.open();
    private ServerMock m_server;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void aStashDugAfterTheSaveComesBackAfterACrash()
    {
        m_stashes.add(NEAR);
        m_stashes.save();
        m_stashes.remove(NEAR);

        assertEquals(Set.of(NEAR), m_stored.open().all());
    }

    @Test
    void aStashDugBeforeTheSaveDoesNotComeBack()
    {
        m_stashes.add(NEAR);
        m_stashes.add(FAR);
        m_stashes.remove(NEAR);
        m_stashes.save();

        assertEquals(Set.of(FAR), m_stored.open().all());
    }

    @Test
    void savesOnlyAChange()
    {
        m_stashes.save();
        m_stashes.add(NEAR);
        m_stashes.save();
        m_stashes.add(NEAR);
        m_stashes.remove(FAR);
        m_stashes.save();

        assertEquals(1, m_stored.writes());
    }

    @Test
    void triesAgainAfterAFailedSave()
    {
        m_stored.setBroken(true);
        m_stashes.add(NEAR);
        m_stashes.save();
        m_stored.setBroken(false);
        m_stashes.save();

        assertEquals(Set.of(NEAR), m_stored.findAll().keySet());
    }

    @Test
    void becomesOldThenDisappears()
    {
        m_stashes.add(NEAR);
        m_stored.pass(MemoryStashes.OLD_AGE.minusSeconds(1));
        m_stashes.add(FAR);
        assertFalse(m_stashes.isOld(NEAR));

        m_stored.pass(Duration.ofSeconds(1));
        assertTrue(m_stashes.isOld(NEAR));
        assertFalse(m_stashes.isOld(FAR));

        m_stashes.removeOlderThan(MemoryStashes.OLD_AGE);
        assertEquals(Set.of(FAR), m_stashes.all());
        assertFalse(m_stashes.isOld(NEAR));
    }

    @Test
    void keepsItsAgeAfterARestart()
    {
        m_stashes.add(NEAR);
        m_stashes.save();
        m_stored.pass(MemoryStashes.OLD_AGE);

        assertTrue(m_stored.open().isOld(NEAR));
    }

    @Test
    void findsTheNearestOfTheWorld()
    {
        m_stashes.add(NEAR);
        m_stashes.add(FAR);
        m_stashes.add(new StashPlace("newmap", 400, 64, 10));

        assertEquals(Optional.of(FAR), m_stashes.nearestTo(new Location(m_server.addSimpleWorld("world"), 400, 64, 10)));
        assertEquals(Optional.empty(), m_stashes.nearestTo(new Location(m_server.addSimpleWorld("bunker"), 0, 64, 0)));
        assertEquals(2, m_stashes.countIn("world"));
    }

    @Test
    void aClickBetweenTwoStashesReachesTheNearest()
    {
        StashPlace neighbour = new StashPlace("world", 11, 64, 10);
        m_stashes.add(NEAR);
        m_stashes.add(neighbour);

        assertEquals(Optional.of(NEAR), m_stashes.clickedFrom(NEAR));
        assertEquals(Optional.of(neighbour), m_stashes.clickedFrom(neighbour));
    }

    @ParameterizedTest
    @CsvSource({"world, 10, 64, 10, true", "world, 11, 65, 9, true", "world, 12, 64, 10, false", "world, 10, 66, 10, false",
        "world, 10, 64, 8, false", "newmap, 10, 64, 10, false"})
    void aClickReachesTheBlocksThatTouchIt(String _world, int _x, int _y, int _z, boolean _isReached)
    {
        m_stashes.add(NEAR);

        assertEquals(_isReached, m_stashes.clickedFrom(new StashPlace(_world, _x, _y, _z)).isPresent());
    }
}
