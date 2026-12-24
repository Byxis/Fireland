package fr.byxis.fireland.nest.wave;

import fr.byxis.fireland.nest.definition.Wave;
import java.util.List;

/**
 * How the size of the group changes the number of monsters.
 *
 * @param factors what multiplies the number, for one player, then for two, and so on
 */
public record WaveSizes(List<Double> factors)
{
    /**
     * Copy and check the factors.
     */
    public WaveSizes
    {
        factors = List.copyOf(factors);
        if (!areValid(factors))
        {
            throw new IllegalArgumentException("Each size of group needs a factor above zero, not " + factors);
        }
    }

    /**
     * Check factors that come from a file.
     *
     * @param _factors the factors
     * @return whether there is one at least, and all are above zero
     */
    public static boolean areValid(List<Double> _factors)
    {
        return !_factors.isEmpty() && _factors.stream().allMatch(factor -> factor > 0);
    }

    /**
     * Count the monsters of a wave.
     *
     * @param _wave    the wave
     * @param _players the size of the group, or 0 for a test without group
     * @return the number of monsters, one at least
     */
    public int countMonsters(Wave _wave, int _players)
    {
        if (!_wave.followsGroupSize() || _players == 0)
        {
            return _wave.amount();
        }
        double factor = factors.get(Math.min(_players, factors.size()) - 1);
        return Math.max(1, (int) Math.round(_wave.amount() * factor));
    }
}
