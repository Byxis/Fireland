package fr.byxis.fireland.survival.combat;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * Who is in combat, and until when. Nothing is saved, so a restart ends every combat. Call every method on the main thread.
 */
public class Combats
{
    private final Duration m_length;
    private final InstantSource m_clock;
    private final Map<UUID, Combat> m_combats = new HashMap<>();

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
        return enter(_player, attackerOf(_player).orElse(null));
    }

    /**
     * Put a player in combat after a hit, or start the time again.
     *
     * @param _player   the player who was hit
     * @param _attacker who hit them, or null if nobody did
     * @return whether the player was not in combat before
     */
    public boolean enter(UUID _player, @Nullable UUID _attacker)
    {
        boolean isNew = !isFighting(_player);
        m_combats.put(_player, new Combat(m_clock.instant().plus(m_length), _attacker));
        return isNew;
    }

    /**
     * Get the last one who hit a player during their combat. The game itself forgets it after five seconds.
     *
     * @param _player the player
     * @return the attacker, or nothing if nobody hit the player or if the combat is over
     */
    public Optional<UUID> attackerOf(UUID _player)
    {
        return isFighting(_player) ? Optional.ofNullable(m_combats.get(_player).attacker()) : Optional.empty();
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
        Combat combat = m_combats.get(_player);
        Instant now = m_clock.instant();
        return combat == null || combat.end().isBefore(now) ? Duration.ZERO : Duration.between(now, combat.end());
    }

    /**
     * Count the seconds to show to a player. A second that has begun counts, so a new combat shows its full length.
     *
     * @param _remaining the time left
     * @return the seconds, rounded up
     */
    static long secondsToShow(Duration _remaining)
    {
        return _remaining.plusSeconds(1).minusNanos(1).toSeconds();
    }

    /**
     * End the combat of a player before its time.
     *
     * @param _player the player
     */
    public void leave(UUID _player)
    {
        m_combats.remove(_player);
    }

    /**
     * Forget the combats whose time is over.
     *
     * @return the players whose combat ended since the last call
     */
    public Set<UUID> removeEnded()
    {
        Set<UUID> ended = new HashSet<>(m_combats.keySet());
        ended.removeIf(this::isFighting);
        m_combats.keySet().removeAll(ended);
        return ended;
    }

    private record Combat(Instant end, @Nullable UUID attacker)
    {
    }
}
