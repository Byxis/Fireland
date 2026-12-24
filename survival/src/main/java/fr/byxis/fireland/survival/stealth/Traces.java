package fr.byxis.fireland.survival.stealth;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The last actions of the connected players, kept in memory only. Use it on the main thread.
 */
public class Traces
{
    private final Map<Trace, Duration> m_durations;
    private final InstantSource m_clock;
    private final Map<UUID, Map<Trace, Instant>> m_ends = new HashMap<>();

    /**
     * Create the traces.
     *
     * @param _durations how long each trace lasts
     * @param _clock     the current time
     */
    public Traces(Map<Trace, Duration> _durations, InstantSource _clock)
    {
        this.m_durations = Map.copyOf(_durations);
        this.m_clock = _clock;
    }

    /**
     * Remember an action. Its time starts again if the player already did it.
     *
     * @param _player the player
     * @param _trace  what they did
     */
    public void leave(UUID _player, Trace _trace)
    {
        m_ends.computeIfAbsent(_player, player -> new EnumMap<>(Trace.class))
                .put(_trace, m_clock.instant().plus(m_durations.get(_trace)));
    }

    /**
     * Tell if an action of a player still counts.
     *
     * @param _player the player
     * @param _trace  the action
     * @return false if they did not do it, or too long ago
     */
    public boolean isFresh(UUID _player, Trace _trace)
    {
        Instant end = m_ends.getOrDefault(_player, Map.of()).get(_trace);
        return end != null && m_clock.instant().isBefore(end);
    }

    /**
     * Forget a player who leaves.
     *
     * @param _player the player
     */
    public void forget(UUID _player)
    {
        m_ends.remove(_player);
    }
}
