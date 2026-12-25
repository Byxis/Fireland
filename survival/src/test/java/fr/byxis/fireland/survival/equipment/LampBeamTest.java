package fr.byxis.fireland.survival.equipment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LampBeamTest
{
    private static final LampBeam BEAM = new LampBeam(18, 13);

    @Test
    void getsBrighterUntilItsRange()
    {
        Map<Double, Integer> lights = BEAM.lightsWithin(18);

        assertEquals(List.of(7, 9, 11, 13), List.copyOf(lights.values()));
        assertEquals(18, List.copyOf(lights.keySet()).getLast());
    }

    @Test
    void keepsItsBrightnessOnACloseWall()
    {
        assertEquals(Map.of(2.0, 7, 5.0, 13), BEAM.lightsWithin(5));
        assertEquals(Map.of(0.0, 13), BEAM.lightsWithin(0));
    }

    @Test
    void refusesALampThatCannotLight()
    {
        assertThrows(IllegalArgumentException.class, () -> new LampBeam(0, 13));
        assertThrows(IllegalArgumentException.class, () -> new LampBeam(18, 6));
        assertThrows(IllegalArgumentException.class, () -> new LampBeam(18, 16));
    }
}
