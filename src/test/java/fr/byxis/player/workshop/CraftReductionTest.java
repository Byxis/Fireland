package fr.byxis.player.workshop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import org.junit.jupiter.api.Test;

class CraftReductionTest
{
    private static int percent(String... _permissions)
    {
        return CraftReduction.percent(Set.of(_permissions)::contains);
    }

    @Test
    void givesTheReductionOfTheRank()
    {
        assertEquals(20, percent("fireland.workshop.reduction.20"));
        assertEquals(30, percent("fireland.workshop.reduction.30"));
        assertEquals(50, percent("fireland.workshop.reduction.50"));
    }

    @Test
    void keepsTheBestReduction()
    {
        assertEquals(50, percent("fireland.workshop.reduction.20", "fireland.workshop.reduction.50"));
    }

    @Test
    void givesNothingWithoutARank()
    {
        assertEquals(0, percent());
    }
}
