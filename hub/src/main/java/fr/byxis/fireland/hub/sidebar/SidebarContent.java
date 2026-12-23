package fr.byxis.fireland.hub.sidebar;

import fr.byxis.fireland.core.message.MessageKey;
import java.math.BigDecimal;
import java.util.Optional;
import net.kyori.adventure.text.format.NamedTextColor;

/**
 * The values of the sidebar of a player at a given moment, without any text.
 *
 * @param money    what they own
 * @param body     what they suffer from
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
     * What a player suffers from.
     *
     * @param infection the name of their infection, or nothing
     * @param isThirsty whether they are thirsty
     * @param food      their food points
     */
    public record Body(Optional<String> infection, boolean isThirsty, int food)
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

    /**
     * How well a player is hidden.
     *
     * @param score from 0 to 100
     * @param color the color of what changes it
     */
    public record Stealth(double score, NamedTextColor color)
    {
    }
}
