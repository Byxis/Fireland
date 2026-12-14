package fr.byxis.fireland.economy;

import fr.byxis.fireland.core.message.MessageKey;
import java.util.Locale;

/**
 * Why money or tokens move. The names are stored on the invoices and in the statistics, so never change them.
 */
public enum Reason implements MessageKey
{
    /** Something bought in a shop. */
    SHOP,
    /** Something sold to a shop. */
    SALE,
    /** A skin. */
    SKIN,
    /** A craft finished sooner. */
    WORKSHOP,
    /** A finished quest. */
    QUEST,
    /** The reward of a level. */
    LEVEL,
    /** The reward of an essaim. */
    ESSAIM,
    /** The reward of a captured zone. */
    ZONE,
    /** A better bunker. */
    BUNKER,
    /** Money given to a faction, or taken from it. */
    FACTION,
    /** A change of nation. */
    NATION,
    /** A trip by helicopter. */
    TRAVEL,
    /** A bounty, offered or won. */
    BOUNTY,
    /** A booster bought, or the money it brings. */
    BOOSTER,
    /** The money of a player, received by the one who killed them. */
    KILL,
    /** The money lost by a player who dies. */
    DEATH,
    /** Money sent to another player. */
    TRANSFER,
    /** Money that goes from the pocket to the bank, or back. */
    BANK_TRANSFER,
    /** A better bank. */
    BANK_UPGRADE,
    /** A change made by the staff. */
    STAFF,
    /** Tokens given back. */
    REFUND,
    /** An invoice written before the version 6. */
    LEGACY;

    @Override
    public String path()
    {
        return "economy.reason." + name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
