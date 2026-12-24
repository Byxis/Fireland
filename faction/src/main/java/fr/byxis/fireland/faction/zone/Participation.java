package fr.byxis.fireland.faction.zone;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * How long each member of one faction took part in a capture.
 */
class Participation
{
    private static final int SECONDS_INSIDE = 60;

    private final Map<UUID, Integer> m_inside = new HashMap<>();
    private final Map<UUID, Integer> m_near = new HashMap<>();
    private int m_duration;

    /**
     * Count one second.
     *
     * @param _inside the members in the circle
     * @param _near   the members around the zone, with the ones in the circle
     */
    void count(Set<UUID> _inside, Set<UUID> _near)
    {
        m_duration++;
        _inside.forEach(player -> m_inside.merge(player, 1, Integer::sum));
        _near.forEach(player -> m_near.merge(player, 1, Integer::sum));
    }

    /**
     * Get who took part: one minute in the circle, or half of the capture around the zone.
     *
     * @return the players
     */
    Set<UUID> participants()
    {
        Set<UUID> participants = new HashSet<>();
        m_inside.forEach((player, seconds) -> addIf(seconds >= SECONDS_INSIDE, player, participants));
        m_near.forEach((player, seconds) -> addIf(2 * seconds >= m_duration, player, participants));
        return participants;
    }

    private static void addIf(boolean _tookPart, UUID _player, Set<UUID> _participants)
    {
        if (_tookPart)
        {
            _participants.add(_player);
        }
    }
}
