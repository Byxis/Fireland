package fr.byxis.fireland.survival.combat;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Who is in combat, and until when. Nothing is saved, so a restart ends every combat. Call every method on the main thread.
 */
public class Combats
{
    private final Duration m_length;
    private final InstantSource m_clock;
    private final Map<UUID, Instant> m_ends = new HashMap<>();

    /**
     * Create the list.
     *
     * @param _length how long a combat lasts after the last hit
     * @param _clock  the current time
     */
    public Combats(Duration _length, InstantSource _clock)
    {
        this.m_length = _length;
        this.m_clock = _clock;
    }

    /**
     * Put a player in combat, or start the time again.
     *
     * @param _player the player
     * @return whether the player was not in combat before
     */
    public boolean enter(UUID _player)
    {
        boolean isNew = !isFighting(_player);
        m_ends.put(_player, m_clock.instant().plus(m_length));
        return isNew;
    }

    /**
     * Tell if a player is in combat.
     *
     * @param _player the player
     * @return whether the combat goes on
     */
    public boolean isFighting(UUID _player)
    {
        return remaining(_player).isPositive();
    }

    /**
     * Get the time left.
     *
     * @param _player the player
     * @return the time, or zero if the player is not in combat
     */
    public Duration remaining(UUID _player)
    {
        Instant end = m_ends.get(_player);
        Instant now = m_clock.instant();
        return end == null || end.isBefore(now) ? Duration.ZERO : Duration.between(now, end);
    }

    /**
     * End the combat of a player before its time.
     *
     * @param _player the player
     */
    public void leave(UUID _player)
    {
        m_ends.remove(_player);
    }

    /**
     * Forget the combats whose time is over.
     *
     * @return the players whose combat ended since the last call
     */
    public Set<UUID> removeEnded()
    {
        Set<UUID> ended = new HashSet<>(m_ends.keySet());
        ended.removeIf(this::isFighting);
        m_ends.keySet().removeAll(ended);
        return ended;
    }
}
