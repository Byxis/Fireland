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
        if (factors.isEmpty() || factors.stream().anyMatch(factor -> factor <= 0))
        {
            throw new IllegalArgumentException("Each size of group needs a factor above zero, not " + factors);
        }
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
