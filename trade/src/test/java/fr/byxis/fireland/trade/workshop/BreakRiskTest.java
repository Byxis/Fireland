package fr.byxis.fireland.trade.workshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.random.RandomGenerator;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class BreakRiskTest
{
    private static final int DRAWS = 100_000;

    @Test
    void breaksAboutOneItemOutOfTen()
    {
        BreakRisk risk = new BreakRisk(10, new Random(42));
        Craft craft = craft(false);

        long broken = IntStream.range(0, DRAWS).filter(draw -> risk.breaks(craft)).count();

        assertEquals(0.10, (double) broken / DRAWS, 0.01);
    }

    @Test
    void neverBreaksAProtectedItem()
    {
        BreakRisk certain = new BreakRisk(100, RandomGenerator.getDefault());

        assertFalse(certain.breaks(craft(true)));
    }

    @Test
    void neverBreaksWithoutRisk()
    {
        BreakRisk none = new BreakRisk(0, new Random(42));
        Craft craft = craft(false);

        assertEquals(0, IntStream.range(0, DRAWS).filter(draw -> none.breaks(craft)).count());
    }

    @Test
    void refusesARiskThatIsNotAPercentage()
    {
        RandomGenerator random = RandomGenerator.getDefault();

        assertThrows(IllegalArgumentException.class, () -> new BreakRisk(101, random));
        assertThrows(IllegalArgumentException.class, () -> new BreakRisk(-1, random));
    }

    private static Craft craft(boolean _isProtected)
    {
        return new Craft(UUID.randomUUID(), "ak47", Map.of("scrap", 1), Recipes.NOW, Recipes.NOW, _isProtected);
    }
}
