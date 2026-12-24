package fr.byxis.fireland.survival.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CombatsTest
{
    private static final Duration LENGTH = Duration.ofSeconds(30);

    private final UUID m_player = UUID.randomUUID();
    private Instant m_now = Instant.parse("2027-01-01T12:00:00Z");
    private final Combats m_combats = new Combats(LENGTH, () -> m_now);

    @Test
    void startsOnlyOnce()
    {
        assertTrue(m_combats.enter(m_player));
        assertFalse(m_combats.enter(m_player));
    }

    @Test
    void lastsUntilItsExactEnd()
    {
        m_combats.enter(m_player);

        m_now = m_now.plus(LENGTH).minusMillis(1);
        assertTrue(m_combats.isFighting(m_player));

        m_now = m_now.plusMillis(1);
        assertFalse(m_combats.isFighting(m_player));
        assertEquals(Duration.ZERO, m_combats.remaining(m_player));
    }

    @Test
    void showsASecondUntilItIsOver()
    {
        assertEquals(30, Combats.secondsToShow(LENGTH));
        assertEquals(30, Combats.secondsToShow(LENGTH.minusMillis(5)));
        assertEquals(29, Combats.secondsToShow(LENGTH.minusSeconds(1)));
        assertEquals(1, Combats.secondsToShow(Duration.ofMillis(1)));
        assertEquals(0, Combats.secondsToShow(Duration.ZERO));
    }

    @Test
    void startsAgainFromTheLastHit()
    {
        m_combats.enter(m_player);
        m_now = m_now.plusSeconds(20);

        m_combats.enter(m_player);

        assertEquals(LENGTH, m_combats.remaining(m_player));
    }

    @Test
    void startsANewOneWhenTheLastOneIsOver()
    {
        m_combats.enter(m_player);
        m_now = m_now.plus(LENGTH);

        assertTrue(m_combats.enter(m_player));
    }

    @Test
    void givesEachEndedCombatOnce()
    {
        UUID other = UUID.randomUUID();
        m_combats.enter(m_player);
        m_now = m_now.plusSeconds(10);
        m_combats.enter(other);
        m_now = m_now.plusSeconds(20);

        assertEquals(Set.of(m_player), m_combats.removeEnded());
        assertEquals(Set.of(), m_combats.removeEnded());
        assertTrue(m_combats.isFighting(other));
    }

    @Test
    void remembersTheLastAttackerUntilTheEnd()
    {
        UUID attacker = UUID.randomUUID();
        m_combats.enter(m_player, UUID.randomUUID());
        m_combats.enter(m_player, attacker);
        m_combats.enter(m_player);

        m_now = m_now.plus(LENGTH).minusMillis(1);
        assertEquals(Optional.of(attacker), m_combats.attackerOf(m_player));

        m_now = m_now.plusMillis(1);
        assertEquals(Optional.empty(), m_combats.attackerOf(m_player));
        m_combats.enter(m_player);
        assertEquals(Optional.empty(), m_combats.attackerOf(m_player));
    }

    @Test
    void forgetsAPlayerWhoLeaves()
    {
        m_combats.enter(m_player);

        m_combats.leave(m_player);

        assertFalse(m_combats.isFighting(m_player));
        assertEquals(Duration.ZERO, m_combats.remaining(m_player));
    }
}
