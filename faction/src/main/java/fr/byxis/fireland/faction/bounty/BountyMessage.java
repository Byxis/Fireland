package fr.byxis.fireland.faction.bounty;

import fr.byxis.fireland.core.message.MessageKey;
import java.util.Locale;

/**
 * The texts of the bounties.
 */
public enum BountyMessage implements MessageKey
{
    /** The player offered money for somebody. */
    OFFER_DONE,
    /** Somebody offered money for the player. */
    OFFER_RECEIVED,
    /** The killer received the bounty. */
    PAID_KILLER,
    /** The player who died learns who received the bounty. */
    PAID_TARGET,
    /** Everyone else learns it. */
    PAID_EVERYONE,
    /** The player cannot target themselves. */
    REFUSED_YOURSELF,
    /** The target is in the same faction. */
    REFUSED_SAME_FACTION,
    /** The target is not connected any more. */
    REFUSED_AWAY,
    /** The title of the first menu, which is also the one of the others. */
    MENU_TITLE,
    /** The button to choose a player. */
    MENU_ADD,
    /** The button of the list. */
    MENU_LIST,
    /** The name of a player. */
    MENU_PLAYER,
    /** The money offered for the player. */
    MENU_AMOUNT,
    /** When the bounty ends. */
    MENU_END,
    /** Nobody has a bounty, or nobody can receive one. */
    MENU_EMPTY,
    /** The button that adds money. */
    MENU_MORE,
    /** The button that removes money. */
    MENU_LESS,
    /** The button that pays. */
    MENU_CONFIRM;

    @Override
    public String path()
    {
        return "bounty." + name().toLowerCase(Locale.ROOT).replaceFirst("_", ".").replace('_', '-');
    }
}
