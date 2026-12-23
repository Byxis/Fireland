package fr.byxis.fireland.faction.bounty;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * The money offered for a player.
 *
 * @param target   the player
 * @param amount   the money, from everyone who offered some
 * @param raisedAt when somebody offered money for the last time
 */
public record Bounty(UUID target, long amount, Instant raisedAt)
{
    /**
     * Offer more money, which gives the bounty its whole duration again.
     *
     * @param _amount what is added
     * @param _now    the date
     * @return the changed bounty
     */
    Bounty raise(long _amount, Instant _now)
    {
        return new Bounty(target, amount + _amount, _now);
    }

    /**
     * Get when the bounty ends.
     *
     * @param _duration how long a bounty lasts
     * @return the date
     */
    Instant endsAt(Duration _duration)
    {
        return raisedAt.plus(_duration);
    }
}
