package fr.byxis.fireland.nest.reward;

import java.time.Duration;
import java.time.Instant;
import org.jetbrains.annotations.Nullable;

/**
 * What a player did in one nest.
 *
 * @param lastSuccess the date of the last success
 * @param lastReward  when the player last received the rewards that have a delay, or null
 * @param successes   how many times the player succeeded
 * @param pet         the permission of the pet won there, or null
 */
public record Completion(Instant lastSuccess, @Nullable Instant lastReward, int successes, @Nullable String pet)
{
    /**
     * Tell if the rewards with a delay can be given again.
     *
     * @param _delay the delay between two rewards
     * @param _now   the current date
     * @return whether the delay is over
     */
    public boolean isRewardDue(Duration _delay, Instant _now)
    {
        return lastReward == null || !lastReward.plus(_delay).isAfter(_now);
    }
}
