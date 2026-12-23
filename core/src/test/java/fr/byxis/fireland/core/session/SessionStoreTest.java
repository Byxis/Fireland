package fr.byxis.fireland.core.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.persistence.RepositoryException;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayDeque;
import java.util.Optional;
import java.util.Queue;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SessionStoreTest
{
    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private final MemoryRepository m_repository = new MemoryRepository();
    private final Queue<Runnable> m_waitingSaves = new ArrayDeque<>();
    private Instant m_now = Instant.parse("2026-01-01T00:00:00Z");
    private SessionStore<Integer> m_store;

    @BeforeEach
    void setUp()
    {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        InstantSource clock = () -> m_now;
        m_store = new SessionStore<>(m_repository, m_waitingSaves::add, clock, logger);
    }

    private void enter()
    {
        m_store.load(PLAYER);
        assertTrue(m_store.join(PLAYER));
    }

    private void runSaves()
    {
        while (!m_waitingSaves.isEmpty())
        {
            m_waitingSaves.remove().run();
        }
    }

    @Test
    void givesTheStoredDataOfAConnectedPlayer()
    {
        m_repository.save(PLAYER, 10);

        enter();

        assertEquals(Optional.of(10), m_store.find(PLAYER));
    }

    @Test
    void savesOnlyThePaidChangeAtOnce()
    {
        enter();
        m_store.update(PLAYER, value -> value + 1);

        assertEquals(11, m_store.updateNow(PLAYER, value -> value + 10));
        runSaves();

        assertEquals(10, m_repository.row(PLAYER));
        assertEquals(Optional.of(11), m_store.find(PLAYER));
        assertEquals(1, m_store.countUnsaved());

        m_store.saveAll();
        runSaves();
        assertEquals(11, m_repository.row(PLAYER));
    }

    @Test
    void addsThePaidChangeToASaveThatWaits()
    {
        enter();
        m_store.update(PLAYER, value -> value + 1);
        m_store.saveAll();
        m_store.updateNow(PLAYER, value -> value + 10);
        runSaves();

        assertEquals(11, m_repository.row(PLAYER));
        assertEquals(0, m_store.countUnsaved());
    }

    @Test
    void savesThePaidChangeLaterWhenTheDatabaseFails()
    {
        enter();
        m_repository.setBroken(true);
        m_store.updateNow(PLAYER, value -> value + 10);
        runSaves();

        m_repository.setBroken(false);
        m_store.saveAll();
        runSaves();

        assertEquals(10, m_repository.row(PLAYER));
    }

    @Test
    void forgetsAPlayerWhoLeftBeforeThePaidChange()
    {
        enter();
        m_store.leave(PLAYER);
        m_store.updateNow(PLAYER, value -> value + 10);
        runSaves();

        assertEquals(10, m_repository.row(PLAYER));
        assertTrue(m_store.find(PLAYER).isEmpty());
    }

    @Test
    void savesTheChangesWhenThePlayerLeavesThenForgetsThem()
    {
        enter();
        assertEquals(5, m_store.update(PLAYER, value -> value + 5));

        m_store.leave(PLAYER);
        runSaves();

        assertEquals(5, m_repository.row(PLAYER));
        assertTrue(m_store.find(PLAYER).isEmpty());
    }

    @Test
    void doesNotWriteDataThatDidNotChange()
    {
        enter();

        m_store.leave(PLAYER);
        runSaves();

        assertEquals(0, m_repository.saveCount());
        assertTrue(m_store.find(PLAYER).isEmpty());
    }

    @Test
    void neverSavesOnTheThreadOfTheCaller()
    {
        enter();
        m_store.update(PLAYER, value -> 5);

        m_store.leave(PLAYER);

        assertNull(m_repository.row(PLAYER));
    }

    @Test
    void refusesAChangeWithoutASession()
    {
        assertThrows(IllegalStateException.class, () -> m_store.update(PLAYER, value -> 5));
    }

    @Test
    void reportsAFailedLoadingAndKeepsNoSession()
    {
        m_repository.setBroken(true);

        assertThrows(RepositoryException.class, () -> m_store.load(PLAYER));

        assertFalse(m_store.join(PLAYER));
    }

    @Test
    void keepsTheDataAndTriesAgainWhenASaveFails()
    {
        enter();
        m_store.update(PLAYER, value -> 5);
        m_repository.setBroken(true);
        m_store.leave(PLAYER);
        runSaves();

        m_repository.setBroken(false);
        m_store.saveAll();
        runSaves();

        assertEquals(5, m_repository.row(PLAYER));
        assertTrue(m_store.find(PLAYER).isEmpty());
    }

    @Test
    void givesTheLatestDataToAPlayerWhoComesBackBeforeTheSave()
    {
        enter();
        m_store.update(PLAYER, value -> 5);
        m_store.leave(PLAYER);

        enter();
        runSaves();

        assertEquals(Optional.of(5), m_store.find(PLAYER));
        assertEquals(5, m_repository.row(PLAYER));
    }

    @Test
    void keepsTheSessionWhenANewConnectionReplacesTheOldOne()
    {
        enter();
        m_store.load(PLAYER);
        m_store.leave(PLAYER);
        runSaves();

        assertTrue(m_store.join(PLAYER));
        runSaves();

        assertTrue(m_store.find(PLAYER).isPresent());
    }

    @Test
    void keepsAChangeMadeDuringASave()
    {
        enter();
        m_store.update(PLAYER, value -> 5);
        m_store.saveAll();
        m_store.update(PLAYER, value -> 6);
        runSaves();

        m_store.leave(PLAYER);
        runSaves();

        assertEquals(6, m_repository.row(PLAYER));
    }

    @Test
    void savesTheDataAsItWasAtTheMomentOfTheSave()
    {
        enter();
        m_store.update(PLAYER, value -> 5);
        m_store.saveAll();
        m_store.update(PLAYER, value -> 0);
        runSaves();
        assertEquals(5, m_repository.row(PLAYER));

        m_store.saveAll();
        m_store.update(PLAYER, value -> 9);
        runSaves();
        assertEquals(0, m_repository.row(PLAYER));
        assertEquals(1, m_store.countUnsaved());
    }

    @Test
    void writesAValueThatCameBackWhileTheFirstSaveWaited()
    {
        enter();
        m_store.update(PLAYER, value -> 5);
        m_store.saveAll();
        m_store.update(PLAYER, value -> 0);
        m_store.saveAll();
        runSaves();

        assertEquals(0, m_repository.row(PLAYER));
        assertEquals(0, m_store.countUnsaved());
    }

    @Test
    void forgetsAPlayerWhoNeverFinishedTheConnection()
    {
        m_store.load(PLAYER);
        m_store.saveAll();
        runSaves();
        assertTrue(m_store.find(PLAYER).isPresent());

        m_now = m_now.plus(Duration.ofMinutes(11));
        m_store.saveAll();
        runSaves();

        assertTrue(m_store.find(PLAYER).isEmpty());
    }
}
