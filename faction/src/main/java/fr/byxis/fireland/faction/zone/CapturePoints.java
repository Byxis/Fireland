package fr.byxis.fireland.faction.zone;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The points of a zone, which belong to one faction at a time. They are counted in seconds of capture, so a zone that takes
 * five minutes is complete after 300 of them.
 *
 * @param faction the number of the faction that has the points, or empty if there are none
 * @param seconds the points, from 0
 */
record CapturePoints(Optional<Integer> faction, int seconds)
{
    private static final int COMPLETE = 100;
    private static final int OWNER_PERCENT = 90;
    private static final int LOSS = 2;

    /**
     * Get the points of a zone before any capture.
     *
     * @param _owner the faction that owns the zone, or empty
     * @param _total the seconds of a whole capture
     * @return 90 percent for an owner, and nothing for a free zone
     */
    static CapturePoints start(Optional<Integer> _owner, int _total)
    {
        return new CapturePoints(_owner, _owner.isPresent() ? highest(true, _total) : 0);
    }

    /**
     * Find the faction that has more players than each other one.
     *
     * @param _players the number of players of each faction in the circle
     * @return the faction, or empty if nobody is there or if the first place is shared
     */
    static Optional<Integer> leaderOf(Map<Integer, Integer> _players)
    {
        int most = _players.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        List<Integer> first = _players.entrySet().stream().filter(faction -> faction.getValue() == most)
                .map(Map.Entry::getKey).toList();
        return first.size() == 1 ? Optional.of(first.getFirst()) : Optional.empty();
    }

    /**
     * Move the points for one second.
     *
     * @param _players the number of players of each faction in the circle, without the absent factions
     * @param _owner   the faction that owns the zone, or empty
     * @param _total   the seconds of a whole capture
     * @return the points one second later
     */
    CapturePoints advance(Map<Integer, Integer> _players, Optional<Integer> _owner, int _total)
    {
        if (_players.isEmpty())
        {
            return _owner.isPresent() ? this : down();
        }
        Optional<Integer> leader = leaderOf(_players);
        if (leader.isEmpty())
        {
            return this;
        }
        if (seconds > 0 && !faction.equals(leader))
        {
            return down();
        }
        return new CapturePoints(leader, Math.min(seconds + 1, highest(leader.equals(_owner), _total)));
    }

    /**
     * Get the points as the players see them.
     *
     * @param _total the seconds of a whole capture
     * @return the points, from 0 to 100
     */
    int percent(int _total)
    {
        return Math.min(seconds * COMPLETE / _total, COMPLETE);
    }

    /**
     * Tell whether the zone is captured.
     *
     * @param _total the seconds of a whole capture
     * @return true at 100 percent
     */
    boolean isComplete(int _total)
    {
        return percent(_total) == COMPLETE;
    }

    private CapturePoints down()
    {
        int left = Math.max(seconds - LOSS, 0);
        return new CapturePoints(left == 0 ? Optional.empty() : faction, left);
    }

    private static int highest(boolean _isOwner, int _total)
    {
        return _isOwner ? _total * OWNER_PERCENT / COMPLETE : _total;
    }
}
