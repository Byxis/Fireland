package fr.byxis.fireland.hub.welcome;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.persistence.RepositoryException;
import fr.byxis.fireland.hub.language.LanguageChoice;
import fr.byxis.fireland.hub.player.AgeAnswer;
import fr.byxis.fireland.hub.player.HubPlayer;
import fr.byxis.fireland.hub.player.HubPlayers;
import fr.byxis.fireland.hub.player.MemoryHubPlayers;
import fr.byxis.fireland.hub.player.RulesAcceptance;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WelcomeTest
{
    private static final UUID ANNA = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2027-01-01T12:00:00Z");
    private static final int VERSION = 2;
    private static final HubPlayer COMPLETE = new HubPlayer(LanguageChoice.AUTOMATIC, new RulesAcceptance(VERSION, NOW),
            new AgeAnswer(true, NOW), false);

    private final List<WelcomeWindow> m_shown = new ArrayList<>();
    private MemoryHubPlayers m_memory;
    private Welcome m_welcome;

    @BeforeEach
    void setUp()
    {
        m_memory = new MemoryHubPlayers();
        m_welcome = new Welcome(new HubPlayers(m_memory, m_memory.store()), VERSION, InstantSource.fixed(NOW));
    }

    private WelcomeOutcome answer(WelcomeAnswer... _answers)
    {
        Queue<WelcomeAnswer> answers = new ArrayDeque<>(List.of(_answers));
        return m_welcome.ask(ANNA, window ->
        {
            m_shown.add(window);
            return Optional.ofNullable(answers.poll());
        });
    }

    @Test
    void asksEverythingToANewPlayer()
    {
        assertEquals(WelcomeOutcome.ADMITTED,
                answer(WelcomeAnswer.FRENCH, WelcomeAnswer.ACCEPT, WelcomeAnswer.OLD_ENOUGH));

        assertEquals(List.of(WelcomeWindow.LANGUAGE, WelcomeWindow.RULES, WelcomeWindow.AGE), m_shown);
        assertEquals(COMPLETE.withLanguage(LanguageChoice.FRENCH), m_memory.load(ANNA));
    }

    @Test
    void asksNothingToAPlayerWhoAnswered()
    {
        m_memory.save(ANNA, COMPLETE);

        assertEquals(WelcomeOutcome.ADMITTED, answer());

        assertTrue(m_shown.isEmpty());
    }

    @Test
    void startsAgainAtTheMissingQuestion()
    {
        assertEquals(WelcomeOutcome.TOO_LATE, answer(WelcomeAnswer.ENGLISH));
        assertEquals(LanguageChoice.ENGLISH, m_memory.load(ANNA).languageChoice());
        m_shown.clear();

        answer(WelcomeAnswer.ACCEPT, WelcomeAnswer.OLD_ENOUGH);

        assertEquals(List.of(WelcomeWindow.RULES, WelcomeWindow.AGE), m_shown);
    }

    @Test
    void asksAgainOnlyForNewerRules()
    {
        m_memory.save(ANNA, COMPLETE.withRules(new RulesAcceptance(VERSION - 1, NOW)));
        assertEquals(WelcomeOutcome.ADMITTED, answer(WelcomeAnswer.ACCEPT));
        assertEquals(List.of(WelcomeWindow.RULES), m_shown);
        m_shown.clear();

        m_memory.save(ANNA, COMPLETE.withRules(new RulesAcceptance(VERSION + 1, NOW)));
        assertEquals(WelcomeOutcome.ADMITTED, answer());
        assertTrue(m_shown.isEmpty());
    }

    @Test
    void recordsNothingWhenTheRulesAreRefused()
    {
        assertEquals(WelcomeOutcome.RULES_REFUSED, answer(WelcomeAnswer.FRENCH, WelcomeAnswer.REFUSE));

        assertNull(m_memory.load(ANNA).rules());
    }

    @Test
    void warnsAPlayerWhoIsTooYoungAndLetsThemGoBack()
    {
        m_memory.save(ANNA, COMPLETE.withAge(null));

        assertEquals(WelcomeOutcome.ADMITTED,
                answer(WelcomeAnswer.TOO_YOUNG, WelcomeAnswer.BACK, WelcomeAnswer.OLD_ENOUGH));

        assertEquals(List.of(WelcomeWindow.AGE, WelcomeWindow.AGE_WARNING, WelcomeWindow.AGE), m_shown);
        assertFalse(m_memory.load(ANNA).isBlocked());
    }

    @Test
    void blocksAPlayerWhoConfirmsThenAsksNothing()
    {
        m_memory.save(ANNA, COMPLETE.withAge(null));
        assertEquals(WelcomeOutcome.BLOCKED, answer(WelcomeAnswer.TOO_YOUNG, WelcomeAnswer.CONFIRM));
        m_shown.clear();

        assertEquals(WelcomeOutcome.BLOCKED, answer());

        assertTrue(m_shown.isEmpty());
    }

    @Test
    void doesNotBlockAPlayerWhoLeavesDuringTheWarning()
    {
        m_memory.save(ANNA, COMPLETE.withAge(null));

        assertEquals(WelcomeOutcome.TOO_LATE, answer(WelcomeAnswer.TOO_YOUNG));

        assertFalse(m_memory.load(ANNA).isBlocked());
    }

    @Test
    void admitsNobodyWhoseAnswerIsNotWritten()
    {
        m_memory.breakDown();

        assertThrows(RepositoryException.class, () -> answer(WelcomeAnswer.FRENCH));
    }
}
