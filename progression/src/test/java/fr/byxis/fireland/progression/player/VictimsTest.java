package fr.byxis.fireland.progression.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class VictimsTest
{
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 14);
    private static final UUID ANNA = UUID.randomUUID();
    private static final UUID BEN = UUID.randomUUID();

    @Test
    void theSameVictimCountsOnceADay()
    {
        Victims victims = Victims.NONE.add(TODAY, ANNA);

        assertTrue(victims.contains(TODAY, ANNA));
        assertFalse(victims.contains(TODAY, BEN));
        assertFalse(victims.contains(TODAY.plusDays(1), ANNA));
    }

    @Test
    void aNewDayForgetsTheOlderVictims()
    {
        Victims victims = Victims.NONE.add(TODAY, ANNA).add(TODAY.plusDays(1), BEN);

        assertEquals(new Victims(TODAY.plusDays(1), Set.of(BEN)), victims);
    }
}
