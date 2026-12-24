package fr.byxis.fireland.hub.moderation;

import fr.byxis.fireland.analytics.fact.FactType;

/**
 * What the staff does in the staff mode. The player of these facts is the moderator.
 */
public enum StaffFactType implements FactType
{
    /** A moderator entered the mode. */
    STAFF_ENTERED,
    /** A moderator left the mode. The amount is the time inside, in seconds. */
    STAFF_LEFT,
    /** A moderator watched a player. */
    STAFF_WATCHED,
    /** A moderator opened the sheet of a player. */
    STAFF_READ,
    /** A moderator took an item from a player. The amount is the quantity. */
    STAFF_TOOK,
    /** A moderator gave an item to a player. The amount is the quantity. */
    STAFF_GAVE
}
