package fr.byxis.fireland.survival.infection;

import java.time.Instant;

/**
 * An infection that a player has now.
 *
 * @param kind          which one
 * @param end           when it kills the player, even if they are away
 * @param isMinuteGiven whether the player already came back too late once, and received some more time
 */
public record Infection(InfectionKind kind, Instant end, boolean isMinuteGiven)
{
}
