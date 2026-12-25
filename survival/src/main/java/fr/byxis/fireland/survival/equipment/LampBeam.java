package fr.byxis.fireland.survival.equipment;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The beam of a lamp: a few lights in a line, brighter and further apart as they go away from the player, so the ground is lit all
 * along. The last one is where the beam stops, and always has the full brightness.
 *
 * @param range      how far the lamp lights, in blocks
 * @param brightness the light level where the beam stops
 */
public record LampBeam(double range, int brightness)
{
    private static final int BRIGHTEST = 15;
    private static final List<Step> STEPS = List.of(new Step(1.0 / 9, 6), new Step(1.0 / 3, 4), new Step(0.6, 2));

    /**
     * Check the values.
     *
     * @throws IllegalArgumentException if the lamp would light nothing, or more than the game can
     */
    public LampBeam
    {
        if (range <= 0 || brightness <= STEPS.getFirst().dimming() || brightness > BRIGHTEST)
        {
            throw new IllegalArgumentException("equipment.yml: a lamp needs a range, and a brightness from "
                    + (STEPS.getFirst().dimming() + 1) + " to " + BRIGHTEST);
        }
    }

    /**
     * Place the lights of the beam.
     *
     * @param _free how far the beam goes before an obstacle, the range at most
     * @return the light level at each distance from the eyes, from the closest one
     */
    Map<Double, Integer> lightsWithin(double _free)
    {
        Map<Double, Integer> lights = new LinkedHashMap<>();
        STEPS.stream().filter(step -> step.share() * range < _free)
                .forEach(step -> lights.put(step.share() * range, brightness - step.dimming()));
        lights.put(_free, brightness);
        return lights;
    }

    private record Step(double share, int dimming)
    {
    }
}
