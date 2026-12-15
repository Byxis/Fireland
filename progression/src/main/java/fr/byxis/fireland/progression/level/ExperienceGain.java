package fr.byxis.fireland.progression.level;

import fr.byxis.fireland.progression.nation.Nation;
import org.jetbrains.annotations.Nullable;

/**
 * The points that something gives.
 *
 * @param points  the normal amount
 * @param favored the nation that receives more, or null if everybody receives the same
 */
public record ExperienceGain(int points, @Nullable Nation favored)
{
    private static final int PERCENT = 100;

    /**
     * Get the points for a player. The share of the nation is rounded down, then the booster is rounded up.
     *
     * @param _nation         the nation of the player
     * @param _share          the part of each nation
     * @param _boosterPercent what the booster adds, 0 without a booster
     * @return the points
     */
    public int pointsFor(Nation _nation, NationShare _share, int _boosterPercent)
    {
        long shared = (long) points * percentFor(_nation, _share) / PERCENT;
        return Math.toIntExact(Math.ceilDiv(shared * (PERCENT + _boosterPercent), (long) PERCENT));
    }

    private int percentFor(Nation _nation, NationShare _share)
    {
        if (favored == null || _nation == Nation.NEUTRAL)
        {
            return PERCENT;
        }
        return _nation == favored ? _share.favored() : _share.other();
    }
}
