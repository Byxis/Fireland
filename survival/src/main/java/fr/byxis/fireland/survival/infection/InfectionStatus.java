package fr.byxis.fireland.survival.infection;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

/**
 * What the infection does to one player.
 *
 * @param current     the infection, or null if the player is healthy
 * @param immuneUntil until when the player cannot catch one, or null
 */
public record InfectionStatus(@Nullable Infection current, @Nullable Instant immuneUntil)
{
    /** A new player. */
    public static final InfectionStatus HEALTHY = new InfectionStatus(null, null);

    /**
     * Get the infection.
     *
     * @return the infection, or empty if the player is healthy
     */
    public Optional<Infection> infection()
    {
        return Optional.ofNullable(current);
    }

    /**
     * Get the same status with another infection.
     *
     * @param _infection the infection, or null to heal the player
     * @return the new status
     */
    public InfectionStatus withInfection(@Nullable Infection _infection)
    {
        return new InfectionStatus(_infection, immuneUntil);
    }

    /**
     * Tell if a vaccine protects the player.
     *
     * @param _now the current time
     * @return true until the end of the immunity
     */
    public boolean isImmune(Instant _now)
    {
        return immuneUntil != null && _now.isBefore(immuneUntil);
    }

    /**
     * Get how long a vaccine still protects the player.
     *
     * @param _now the current time
     * @return the time left, or zero without any protection
     */
    public Duration immunityLeft(Instant _now)
    {
        return isImmune(_now) ? Duration.between(_now, immuneUntil) : Duration.ZERO;
    }
}
