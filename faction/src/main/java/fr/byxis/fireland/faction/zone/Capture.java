package fr.byxis.fireland.faction.zone;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The capture of one zone, second after second: its points, the faction that attacks, and who takes part. It stays in memory
 * only, so a restart begins again.
 */
class Capture
{
    private final Map<Integer, Participation> m_participations = new HashMap<>();
    private Optional<Integer> m_owner;
    private int m_total;
    private CapturePoints m_points;
    private Optional<Integer> m_attacker = Optional.empty();

    /**
     * Start to follow a zone.
     *
     * @param _owner the faction that owns the zone, or empty
     * @param _total the seconds of a whole capture
     */
    Capture(Optional<Integer> _owner, int _total)
    {
        this.m_owner = _owner;
        this.m_total = _total;
        this.m_points = CapturePoints.start(_owner, _total);
    }

    /**
     * Get the points.
     *
     * @return the points
     */
    CapturePoints points()
    {
        return m_points;
    }

    /**
     * Forget the capture.
     *
     * @param _owner the faction that owns the zone, or empty
     * @param _total the seconds of a whole capture
     */
    void restart(Optional<Integer> _owner, int _total)
    {
        m_owner = _owner;
        m_total = _total;
        m_points = CapturePoints.start(_owner, _total);
        m_attacker = Optional.empty();
        m_participations.clear();
    }

    /**
     * Count one second. When the capture is closed, only the last attacker can go on, as long as it has players in the circle.
     * Another owner or another duration makes everything start again.
     *
     * @param _inside the players of each faction in the circle, without the absent factions
     * @param _near   the players of each faction around the zone, with the ones in the circle
     * @param _isOpen whether a capture can start now
     * @param _owner  the faction that owns the zone, or empty
     * @param _total  the seconds of a whole capture
     */
    void advance(Map<Integer, Set<UUID>> _inside, Map<Integer, Set<UUID>> _near, boolean _isOpen,
            Optional<Integer> _owner, int _total)
    {
        if (!_owner.equals(m_owner) || _total != m_total)
        {
            restart(_owner, _total);
        }
        if (!_isOpen && !isAttacked(_inside))
        {
            restart(_owner, _total);
            return;
        }
        Map<Integer, Integer> players = _inside.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, faction -> faction.getValue().size()));
        Optional<Integer> attacker = CapturePoints.leaderOf(players).filter(faction -> !_owner.equals(Optional.of(faction)));
        if (_isOpen && attacker.isPresent())
        {
            m_attacker = attacker;
        }
        boolean isLate = attacker.isPresent() && !attacker.equals(m_attacker);
        if (!isLate || m_points.seconds() > 0)
        {
            m_points = m_points.advance(players, _owner, _total);
        }
        countParticipants(_inside, _near);
    }

    /**
     * Get the players of a faction who took part since it began.
     *
     * @param _faction the number of the faction
     * @return the players
     */
    Set<UUID> participants(int _faction)
    {
        return Optional.ofNullable(m_participations.get(_faction)).map(Participation::participants).orElse(Set.of());
    }

    private boolean isAttacked(Map<Integer, Set<UUID>> _inside)
    {
        return m_attacker.filter(_inside::containsKey).isPresent();
    }

    private void countParticipants(Map<Integer, Set<UUID>> _inside, Map<Integer, Set<UUID>> _near)
    {
        m_participations.keySet().removeIf(faction -> !_inside.containsKey(faction)
                && !m_points.faction().equals(Optional.of(faction)));
        _inside.keySet().forEach(faction -> m_participations.computeIfAbsent(faction, number -> new Participation()));
        m_participations.forEach((faction, participation) -> participation.count(
                _inside.getOrDefault(faction, Set.of()), _near.getOrDefault(faction, Set.of())));
    }
}
