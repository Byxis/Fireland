package fr.byxis.fireland.nest.reward;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CompletionsTest
{
    private static final Instant NOW = Instant.parse("2026-12-23T12:00:00Z");
    private static final Duration WEEK = Duration.ofDays(7);

    @Test
    void theRewardComesBackOnTheSeventhDay()
    {
        Completions once = Completions.NONE.withSuccess("crypte", true, null, NOW);

        assertTrue(Completions.NONE.isRewardDue("crypte", WEEK, NOW));
        assertFalse(once.isRewardDue("crypte", WEEK, NOW.plus(Duration.ofDays(6))));
        assertFalse(once.isRewardDue("crypte", WEEK, NOW.plus(WEEK).minusSeconds(1)));
        assertTrue(once.isRewardDue("crypte", WEEK, NOW.plus(WEEK)));
        assertTrue(once.isRewardDue("laboratoire", WEEK, NOW));
    }

    @Test
    void aSuccessWithoutRewardKeepsTheDateOfTheLastOne()
    {
        Instant later = NOW.plusSeconds(3600);

        Completions twice = Completions.NONE.withSuccess("crypte", true, "pet", NOW).withSuccess("crypte", false, null, later);

        assertEquals(Optional.of(new Completion(later, NOW, 2, "pet")), twice.in("crypte"));
    }
}
