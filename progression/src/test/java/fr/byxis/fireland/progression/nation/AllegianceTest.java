package fr.byxis.fireland.progression.nation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AllegianceTest
{
    @Test
    void aNewPlayerChoosesForFreeAndCanStayNeutral()
    {
        assertTrue(Allegiance.START.canChoose(Nation.STATE));
        assertTrue(Allegiance.START.canChoose(Nation.OUTCASTS));
        assertEquals(new Allegiance(Nation.NEUTRAL, 0, ChoiceRight.NONE), Allegiance.START.choose(Nation.NEUTRAL));
    }

    @Test
    void aChoiceUsesTheRightAndStartsFromZero()
    {
        Allegiance state = new Allegiance(Nation.STATE, 1500, ChoiceRight.BOUGHT);

        assertEquals(new Allegiance(Nation.OUTCASTS, 0, ChoiceRight.NONE), state.choose(Nation.OUTCASTS));
    }

    @Test
    void aBoughtChangeRefusesTheSameNation()
    {
        Allegiance state = new Allegiance(Nation.STATE, 5, ChoiceRight.NONE).buyChoice();

        assertFalse(state.canChoose(Nation.STATE));
        assertTrue(state.canChoose(Nation.NEUTRAL));
        assertThrows(IllegalStateException.class, () -> state.choose(Nation.STATE));
    }

    @Test
    void refusesAChoiceWithoutTheRight()
    {
        Allegiance state = new Allegiance(Nation.STATE, 5, ChoiceRight.NONE);

        assertFalse(state.canChoose(Nation.OUTCASTS));
        assertThrows(IllegalStateException.class, () -> state.choose(Nation.OUTCASTS));
    }

    @Test
    void refusesToBuyARightThatThePlayerHas()
    {
        assertThrows(IllegalStateException.class, Allegiance.START::buyChoice);
    }

    @ParameterizedTest
    @CsvSource({"STATE, INFECTED, 6", "STATE, PLAYER, 5", "OUTCASTS, PLAYER, 6", "OUTCASTS, INFECTED, 5",
        "NEUTRAL, INFECTED, 5", "NEUTRAL, PLAYER, 5"})
    void onlyTheEnemyOfTheNationCounts(Nation _nation, Enemy _enemy, int _kills)
    {
        assertEquals(_kills, new Allegiance(_nation, 5, ChoiceRight.NONE).kill(_enemy).kills());
    }
}
