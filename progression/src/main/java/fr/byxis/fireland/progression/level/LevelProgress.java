package fr.byxis.fireland.progression.level;

/**
 * How far a player is.
 *
 * @param level      the level
 * @param experience the points gathered since this level, always 0 at the last one
 */
public record LevelProgress(int level, int experience)
{
    /** A new player. */
    public static final LevelProgress START = new LevelProgress(0, 0);

    /**
     * Put a player at the beginning of a level.
     *
     * @param _level the level
     * @param _curve the points of each level
     * @return the progress
     * @throws IllegalArgumentException if this level does not exist
     */
    public static LevelProgress at(int _level, ExperienceCurve _curve)
    {
        if (_level < 0 || _level > _curve.maximum())
        {
            throw new IllegalArgumentException("The level " + _level + " does not exist");
        }
        return new LevelProgress(_level, 0);
    }

    /**
     * Add points, which can reach several levels. The points above the last level are lost.
     *
     * @param _points the points, not negative
     * @param _curve  the points of each level
     * @return the new progress
     */
    public LevelProgress add(int _points, ExperienceCurve _curve)
    {
        if (_points < 0)
        {
            throw new IllegalArgumentException("Cannot add " + _points + " points");
        }
        int reached = level;
        long remaining = (long) experience + _points;
        while (reached < _curve.maximum() && remaining >= _curve.pointsToLeave(reached))
        {
            remaining -= _curve.pointsToLeave(reached);
            reached++;
        }
        return new LevelProgress(reached, reached < _curve.maximum() ? (int) remaining : 0);
    }
}
