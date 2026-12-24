package fr.byxis.fireland.faction;

import fr.byxis.fireland.core.message.MessageKey;
import java.util.Locale;

/**
 * Why the factions refuse something. Each reason is also the text that the player reads.
 */
public enum Refusal implements MessageKey
{
    /** The player has no faction. */
    NO_FACTION,
    /** The role of the player is too weak. */
    NOT_ALLOWED,
    /** The player already has a faction. */
    HAS_FACTION,
    /** The level of the player is too low. */
    LEVEL_TOO_LOW,
    /** The name has a wrong length or a forbidden character. */
    NAME_INVALID,
    /** Another faction has this name. */
    NAME_TAKEN,
    /** The faction already has this name. */
    NAME_UNCHANGED,
    /** The other player already has a faction. */
    TARGET_HAS_FACTION,
    /** The faction has no place left. */
    FACTION_FULL,
    /** The player has no valid invitation from this faction. */
    NOT_INVITED,
    /** The leader wants to leave without giving the leadership. */
    LEADER_STAYS,
    /** The other player is not in the faction. */
    NOT_A_MEMBER,
    /** The role of the player does not allow to kick the other one. */
    CANNOT_KICK,
    /** The other player already has this role. */
    ROLE_UNCHANGED,
    /** The player does not have the money. */
    POCKET_EMPTY,
    /** The pocket of the player cannot hold more money. */
    POCKET_FULL,
    /** The treasury does not have the money. */
    TREASURY_EMPTY,
    /** The treasury cannot hold more money. */
    TREASURY_FULL,
    /** The faction has the last level. */
    LAST_LEVEL,
    /** The files have no such level. */
    LEVEL_UNKNOWN,
    /** The faction already owns the perk. */
    PERK_OWNED,
    /** The faction does not own the perk that is needed. */
    PERK_MISSING,
    /** The level of the faction is too low for the perk. */
    PERK_LEVEL_TOO_LOW,
    /** The paid rank of the leader does not allow to choose a color. */
    COLOR_LOCKED;

    @Override
    public String path()
    {
        return "faction.refused." + name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
