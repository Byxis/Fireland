package fr.byxis.fireland.faction.bunker;

import fr.byxis.fireland.core.message.MessageKey;
import java.util.Locale;

/**
 * Why the bunkers refuse something. Each reason is also the text that the player reads.
 */
public enum BunkerRefusal implements MessageKey
{
    /** The level of the faction is too low. */
    FACTION_LEVEL_TOO_LOW,
    /** The player is not in a safe zone. */
    NOT_SAFE,
    /** The player is in a fight. */
    IN_COMBAT,
    /** The bunker is being changed. */
    UNDER_WORKS,
    /** The bunker must be built first. If it already failed, the log says why. */
    NOT_BUILT,
    /** The player cannot be moved to the bunker. */
    UNAVAILABLE,
    /** The player is already in a bunker. */
    ALREADY_INSIDE,
    /** The player is not in the bunker of their faction. */
    NOT_INSIDE,
    /** The faction never opened its bunker. */
    NO_BUNKER,
    /** Nobody in the bunker invites the player. */
    NOT_INVITED,
    /** The invited player can already enter. */
    TARGET_IS_MEMBER,
    /** The bunker has the last level. */
    LAST_LEVEL,
    /** The chest needs a higher level. */
    CHEST_LOCKED,
    /** The items of the chest cannot be read, and the log says why. */
    CHEST_UNREADABLE,
    /** Only the members and the staff can do it. */
    VISITOR,
    /** The machine has made nothing yet. */
    MACHINE_EMPTY,
    /** The item does not exist now, because its plugin is missing. */
    ITEM_UNAVAILABLE,
    /** The inventory of the player is full. */
    INVENTORY_FULL,
    /** The bunker already has this look. */
    SKIN_UNCHANGED,
    /** The player does not own the look. */
    SKIN_LOCKED,
    /** The look has no schematic for this level. */
    SKIN_MISSING,
    /** The last look is too recent. */
    SKIN_TOO_SOON;

    @Override
    public String path()
    {
        return "bunker.refused." + name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
