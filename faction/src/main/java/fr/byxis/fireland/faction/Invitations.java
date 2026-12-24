package fr.byxis.fireland.faction;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The invitations into the factions. They know the number of the faction, so a new name does not cancel them, and a restart
 * forgets them. Call it on the main thread.
 */
class Invitations
{
    private final Map<UUID, Map<Integer, Instant>> m_ends = new HashMap<>();
    private final Duration m_duration;
    private final Clock m_clock;

    /**
     * Create an empty list.
     *
     * @param _duration how long an invitation is valid
     * @param _clock    gives the hour
     */
    Invitations(Duration _duration, Clock _clock)
    {
        this.m_duration = _duration;
        this.m_clock = _clock;
    }

    /**
     * Invite a player. A second invitation from the same faction starts the duration again.
     *
     * @param _player  the player
     * @param _faction the number of the faction
     */
    void add(UUID _player, int _faction)
    {
        m_ends.computeIfAbsent(_player, player -> new HashMap<>())
                .put(_faction, m_clock.instant().plus(m_duration));
    }

    /**
     * Get the valid invitations of a player.
     *
     * @param _player the player
     * @return the numbers of the factions
     */
    Set<Integer> of(UUID _player)
    {
        Instant now = m_clock.instant();
        return m_ends.getOrDefault(_player, Map.of()).entrySet().stream()
                .filter(invitation -> invitation.getValue().isAfter(now))
                .map(Map.Entry::getKey).collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Cancel every invitation of a player.
     *
     * @param _player the player
     */
    void clear(UUID _player)
    {
        m_ends.remove(_player);
    }

    /**
     * Cancel every invitation of a faction.
     *
     * @param _faction the number of the faction
     */
    void clearFaction(int _faction)
    {
        m_ends.values().forEach(invitations -> invitations.remove(_faction));
    }
}
