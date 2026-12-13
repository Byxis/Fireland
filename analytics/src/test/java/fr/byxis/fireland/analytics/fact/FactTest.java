package fr.byxis.fireland.analytics.fact;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class FactTest
{
    @Test
    void shortensASubjectThatIsTooLongForTheTable()
    {
        assertEquals("a".repeat(100), Facts.death(Facts.ANNA, "a".repeat(101)).subject());
    }

    @Test
    void refusesAnAmountThatTheTableCannotHold()
    {
        assertEquals("9999999999999.99", Facts.purchase(Facts.ANNA, "ak47", "9999999999999.99").amount().toString());
        assertThrows(IllegalArgumentException.class, () -> Facts.purchase(Facts.ANNA, "ak47", "10000000000000"));
    }
}
