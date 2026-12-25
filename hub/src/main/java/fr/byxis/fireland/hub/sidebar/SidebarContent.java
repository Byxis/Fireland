package fr.byxis.fireland.hub.sidebar;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.survival.stealth.Stealth;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Optional;

/**
 * The values of the sidebar of a player at a given moment, without any text.
 *
 * @param money    what they own
 * @param body     the state of their body
 * @param stealth  how well they are hidden
 * @param isWanted whether they have a bounty
 * @param rank     the name of their rank in the nation
 * @param level    their level
 */
public record SidebarContent(Money money, Body body, Stealth stealth, boolean isWanted, MessageKey rank, int level)
{
    /**
     * What a player owns.
     *
     * @param pocket the pocket money
     * @param tokens the tokens, or nothing as long as the database did not answer
     * @param bank   the money of the bank
     */
    public record Money(BigDecimal pocket, Optional<Integer> tokens, int bank)
    {
    }

    /**
     * The state of the body of a player.
     *
     * @param infection the name of their infection, or nothing
     * @param immunity  how long a vaccine still protects them, or zero
     * @param isThirsty whether they are thirsty
     * @param food      their food points
     */
    public record Body(Optional<MessageKey> infection, Duration immunity, boolean isThirsty, int food)
    {
        private static final int HUNGRY = 6;

        /**
         * Tell if the player is hungry.
         *
         * @return true if they are too hungry to sprint
         */
        public boolean isHungry()
        {
            return food <= HUNGRY;
        }
    }
}
