package fr.byxis.fireland.hub.moderation.sheet;

import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.survival.infection.InfectionKind;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Optional;

/**
 * What the staff reads about a connected player, at one moment.
 *
 * @param body    the health and what hurts it
 * @param fight   the combat
 * @param fortune the money and the level
 * @param faction the faction, or empty if the player has none
 * @param area    where the player is
 */
public record PlayerState(Body body, Fight fight, Fortune fortune, Optional<Faction> faction, Area area)
{
    /**
     * The body of a player.
     *
     * @param health      from 0 to 20
     * @param food        from 0 to 20
     * @param thirst      from 0, thirsty, to 100
     * @param infection   the infection, or empty for a healthy player
     * @param isLegBroken whether a leg is broken
     * @param stealth     from 0, seen by everyone, to 100
     */
    public record Body(double health, int food, double thirst, Optional<InfectionKind> infection, boolean isLegBroken,
                       double stealth)
    {
    }

    /**
     * The combat of a player.
     *
     * @param remaining the time left, or zero outside a combat
     * @param attacker  the name of the last one who hit the player
     */
    public record Fight(Duration remaining, Optional<String> attacker)
    {
        /**
         * Tell if the combat goes on.
         *
         * @return whether there is time left
         */
        public boolean isFighting()
        {
            return remaining.isPositive();
        }

        /**
         * Get the time left as the players read it.
         *
         * @return the seconds, rounded up
         */
        public long secondsLeft()
        {
            return remaining.plusSeconds(1).minusNanos(1).toSeconds();
        }
    }

    /**
     * What a player has.
     *
     * @param money  the pocket money
     * @param tokens the tokens, or empty if the database did not give them yet
     * @param level  the level
     * @param bounty the bounty on the player, or zero
     */
    public record Fortune(BigDecimal money, Optional<Integer> tokens, int level, long bounty)
    {
    }
}
