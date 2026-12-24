package fr.byxis.fireland.hub.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.byxis.fireland.core.persistence.RepositoryException;
import fr.byxis.fireland.hub.language.LanguageChoice;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class HubPlayersTest
{
    private static final UUID ANNA = UUID.randomUUID();
    private static final HubPlayer ENGLISH = HubPlayer.NEW.withLanguage(LanguageChoice.ENGLISH);

    private MemoryHubPlayers m_memory;
    private HubPlayers m_players;

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
        m_memory = new MemoryHubPlayers();
        m_players = new HubPlayers(m_memory, m_memory.store());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void chooseEnglish()
    {
        m_players.change(ANNA, player -> player.withLanguage(LanguageChoice.ENGLISH));
    }

    @Test
    void changesAPlayerWhoIsNotConnected()
    {
        chooseEnglish();

        assertEquals(ENGLISH, m_memory.load(ANNA));
        assertEquals(Optional.empty(), m_memory.store().find(ANNA));
    }

    @Test
    void changesTheStoredAndTheConnectedPlayerTogether()
    {
        m_memory.connect(ANNA, "Anna");

        chooseEnglish();

        assertEquals(ENGLISH, m_memory.load(ANNA));
        assertEquals(Optional.of(ENGLISH), m_memory.store().find(ANNA));
    }

    @Test
    void doesNotCountAnAnswerThatWasNotWritten()
    {
        m_memory.connect(ANNA, "Anna");
        m_memory.breakDown();

        assertThrows(RepositoryException.class, this::chooseEnglish);

        assertEquals(Optional.of(HubPlayer.NEW), m_memory.store().find(ANNA));
    }
}
