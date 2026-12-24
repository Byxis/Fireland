package fr.byxis.fireland.nest.definition;

import io.papermc.paper.math.FinePosition;
import java.util.List;

/**
 * Monsters of one kind that appear at one place, one after the other.
 *
 * @param monster          the name of the monster in MythicMobs
 * @param amount           how many appear
 * @param followsGroupSize whether the size of the group changes the amount
 * @param at               where they appear, in the world of the nests
 * @param firstDelay       the seconds before the first one
 * @param delay            the seconds between the first one and the second one
 * @param delayFactor      what multiplies the delay after each monster: at 0.9, each delay is 10 % shorter
 * @param actions          what happens when the last one is gone, in order
 */
public record Wave(String monster, int amount, boolean followsGroupSize, FinePosition at, double firstDelay,
                   double delay, double delayFactor, List<WaveAction> actions)
{
    /**
     * Copy the actions.
     */
    public Wave
    {
        actions = List.copyOf(actions);
    }
}
