package fr.byxis.fireland.core.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.event.RecordingEventPublisher;
import fr.byxis.fireland.core.persistence.RepositoryException;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SessionsTest
{
    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private final MemoryRepository m_tokens = new MemoryRepository();
    private final MemoryRepository m_levels = new MemoryRepository();
    private final RecordingEventPublisher m_events = new RecordingEventPublisher();
    private Sessions m_sessions;
    private SessionStore<Integer> m_tokenStore;
    private SessionStore<Integer> m_levelStore;

    @BeforeEach
    void setUp()
    {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        m_sessions = new Sessions(m_events, logger);
        m_tokenStore = m_sessions.add(m_tokens);
        m_levelStore = m_sessions.add(m_levels);
    }

    @Test
    void savesEveryPlayerBeforeTheServerStops()
    {
        m_sessions.load(PLAYER);
        assertTrue(m_sessions.join(PLAYER));
        m_tokenStore.update(PLAYER, value -> 3);
        m_levelStore.update(PLAYER, value -> 7);

        m_sessions.close();

        assertEquals(3, m_tokens.row(PLAYER));
        assertEquals(7, m_levels.row(PLAYER));
    }

    @Test
    void finishesTheSaveOfAPlayerWhoJustLeft()
    {
        m_sessions.load(PLAYER);
        m_sessions.join(PLAYER);
        m_tokenStore.update(PLAYER, value -> 3);

        m_sessions.leave(PLAYER);
        m_sessions.close();

        assertEquals(3, m_tokens.row(PLAYER));
    }

    @Test
    void refusesAPlayerWhenOnePartOfTheDataIsMissing()
    {
        m_levels.setBroken(true);

        assertThrows(RepositoryException.class, () -> m_sessions.load(PLAYER));

        assertFalse(m_sessions.join(PLAYER));
    }

    @Test
    void savesTheOtherDataWhenOneRepositoryFails()
    {
        m_sessions.load(PLAYER);
        m_sessions.join(PLAYER);
        m_tokenStore.update(PLAYER, value -> 3);
        m_levelStore.update(PLAYER, value -> 7);
        m_tokens.setBroken(true);

        m_sessions.close();

        assertEquals(7, m_levels.row(PLAYER));
    }

    private long countAnnouncedSaves()
    {
        return m_events.events().stream().filter(PlayerDataSaveEvent.class::isInstance).count();
    }

    @Test
    void announcesOneSaveForEveryPlayer()
    {
        m_sessions.leave(PLAYER);
        assertEquals(0, countAnnouncedSaves());

        m_sessions.saveAll();
        assertEquals(1, countAnnouncedSaves());
    }

    @Test
    void announcesNothingWhenTheServerStops()
    {
        m_sessions.close();

        assertEquals(0, countAnnouncedSaves());
    }
}
