package fr.byxis.fireland.trade.recycling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Random;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class YieldTest
{
    private static final int DRAWS = 10_000;

    @Test
    void drawsEveryNumberFromTheMinimumToTheMaximum()
    {
        Yield yield = new Yield("scrap", 2, 10);
        Random random = new Random(42);

        assertEquals(IntStream.rangeClosed(2, 10).boxed().collect(Collectors.toSet()),
                IntStream.range(0, DRAWS).mapToObj(draw -> yield.draw(1, random)).collect(Collectors.toSet()));
    }

    @Test
    void drawsOnceForEachItemOfAStack()
    {
        Yield yield = new Yield("scrap", 0, 1);

        double average = yield.draw(DRAWS, new Random(42)) / (double) DRAWS;

        assertEquals(0.5, average, 0.05);
        assertEquals(64, new Yield("scrap", 1, 1).draw(64, new Random(42)));
    }

    @Test
    void refusesValuesThatMakeNoSense()
    {
        RandomGenerator random = RandomGenerator.getDefault();
        Yield yield = new Yield("scrap", 0, 1);

        assertThrows(IllegalArgumentException.class, () -> new Yield("scrap", -1, 2));
        assertThrows(IllegalArgumentException.class, () -> new Yield("scrap", 3, 2));
        assertThrows(IllegalArgumentException.class, () -> new Yield("scrap", 0, 0));
        assertThrows(IllegalArgumentException.class, () -> yield.draw(0, random));
    }
}
