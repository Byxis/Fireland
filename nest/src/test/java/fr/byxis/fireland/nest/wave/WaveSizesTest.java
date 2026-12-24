package fr.byxis.fireland.nest.wave;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.byxis.fireland.nest.definition.Wave;
import io.papermc.paper.math.Position;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WaveSizesTest
{
    private static final WaveSizes SIZES = new WaveSizes(List.of(0.8, 1.2, 1.6, 2.0));

    private static Wave wave(int _amount, boolean _followsGroupSize)
    {
        return new Wave("Infecte", _amount, _followsGroupSize, Position.FINE_ZERO, 0, 0, 1, List.of());
    }

    @ParameterizedTest
    @CsvSource({"0, 10", "1, 8", "2, 12", "3, 16", "4, 20", "5, 20"})
    void followsTheSizeOfTheGroup(int _players, int _expected)
    {
        assertEquals(_expected, SIZES.countMonsters(wave(10, true), _players));
    }

    @Test
    void keepsTheNumberOfABoss()
    {
        assertEquals(1, SIZES.countMonsters(wave(1, false), 4));
    }

    @Test
    void neverGivesAnEmptyWave()
    {
        assertEquals(1, new WaveSizes(List.of(0.1)).countMonsters(wave(1, true), 1));
    }

    @Test
    void refusesFactorsThatMeanNothing()
    {
        assertThrows(IllegalArgumentException.class, () -> new WaveSizes(List.of()));
        assertThrows(IllegalArgumentException.class, () -> new WaveSizes(List.of(0.8, 0.0)));
    }
}
