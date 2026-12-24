package fr.byxis.fireland.nest.reward;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

/**
 * What a player did in every nest.
 *
 * @param nests each nest where the player succeeded, by its identifier
 */
public record Completions(Map<String, Completion> nests)
{
    /** A player who never succeeded. */
    public static final Completions NONE = new Completions(Map.of());

    /**
     * Copy the nests.
     */
    public Completions
    {
        nests = Map.copyOf(nests);
    }

    /**
     * Get what the player did in a nest.
     *
     * @param _nest the identifier of the nest
     * @return the successes, or empty if there is none
     */
    public Optional<Completion> in(String _nest)
    {
        return Optional.ofNullable(nests.get(_nest));
    }

    /**
     * Tell if the rewards with a delay are due.
     *
     * @param _nest  the identifier of the nest
     * @param _delay the delay between two rewards
     * @param _now   the current date
     * @return whether the player never received them, or long enough ago
     */
    public boolean isRewardDue(String _nest, Duration _delay, Instant _now)
    {
        return in(_nest).map(completion -> completion.isRewardDue(_delay, _now)).orElse(true);
    }

    /**
     * Add a success.
     *
     * @param _nest       the identifier of the nest
     * @param _isRewarded whether the player receives the rewards that have a delay
     * @param _pet        the permission of the pet that the player wins, or null
     * @param _now        the current date
     * @return the new data
     */
    public Completions withSuccess(String _nest, boolean _isRewarded, @Nullable String _pet, Instant _now)
    {
        Completion last = nests.get(_nest);
        Instant reward = last == null ? null : last.lastReward();
        String pet = _pet == null && last != null ? last.pet() : _pet;
        Map<String, Completion> changed = new HashMap<>(nests);
        changed.put(_nest,
                new Completion(_now, _isRewarded ? _now : reward, last == null ? 1 : last.successes() + 1, pet));
        return new Completions(changed);
    }
}
