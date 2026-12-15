package fr.byxis.fireland.progression.level;

import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

/**
 * The points that each level needs.
 */
public final class ExperienceCurve
{
    private final int m_maximum;
    private final NavigableMap<Integer, Slope> m_slopes;

    /**
     * Create the curve.
     *
     * @param _maximum the last level
     * @param _slopes  the parts of the curve, by their first level. One must start at 0
     */
    public ExperienceCurve(int _maximum, Map<Integer, Slope> _slopes)
    {
        if (!_slopes.containsKey(0))
        {
            throw new IllegalArgumentException("The curve does not start at the level 0");
        }
        this.m_maximum = _maximum;
        this.m_slopes = new TreeMap<>(_slopes);
    }

    /**
     * Get the last level.
     *
     * @return the level
     */
    public int maximum()
    {
        return m_maximum;
    }

    /**
     * Get the points needed to reach the next level.
     *
     * @param _level the current level, below the last one
     * @return the points
     */
    public int pointsToLeave(int _level)
    {
        if (_level < 0 || _level >= m_maximum)
        {
            throw new IllegalArgumentException("No level follows the level " + _level);
        }
        Map.Entry<Integer, Slope> slope = m_slopes.floorEntry(_level);
        return slope.getValue().first() + slope.getValue().step() * (_level - slope.getKey());
    }

    /**
     * A part of the curve.
     *
     * @param first the points of its first level
     * @param step  what each level adds
     */
    public record Slope(int first, int step)
    {
    }
}
