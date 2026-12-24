package fr.byxis.fireland.faction.zone;

import fr.byxis.fireland.core.message.MessageKey;
import java.util.Locale;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/**
 * The texts of the zones.
 */
public enum ZoneMessage implements MessageKey
{
    /** A player comes close to a free zone. */
    ENTER_FREE,
    /** A player comes close to a zone that has an owner. */
    ENTER_OWNED,
    /** A player goes away from a zone. */
    LEAVE,
    /** The level of the player is too low to capture. */
    LEVEL_TOO_LOW,
    /** Above the screen: the zone can be captured. */
    BAR_AVAILABLE,
    /** Above the screen: the points of a faction. */
    BAR_POINTS,
    /** Everyone learns that a capture began. */
    ATTACKED,
    /** The players around the zone learn that the points go down. */
    LOSING,
    /** Everyone learns that a zone was captured. */
    CAPTURED,
    /** The members learn what the zone brings. */
    GAIN_RECEIVED,
    /** The members learn what did not fit in the treasury. */
    GAIN_LOST,
    /** The members learn that they held the zone until the end. */
    RELEASED,
    /** The button in the menu of the faction. */
    MENU_BUTTON,
    /** What the button shows. */
    MENU_ABOUT,
    /** The title of the menu of the zones. */
    MENU_TITLE,
    /** The name of a zone in the menu. */
    MENU_NAME,
    /** The zone has no owner. */
    MENU_FREE,
    /** The zone has an owner. */
    MENU_OWNER,
    /** When the zone can be attacked. */
    MENU_CONTESTABLE,
    /** When the zone becomes free. */
    MENU_END,
    /** What the zone brings each day. */
    MENU_DAILY,
    /** How long the faction held the zone. */
    MENU_HELD,
    /** A click starts the teleport. */
    MENU_TRAVEL,
    /** The faction of the player does not own the zone. */
    TRAVEL_NOT_OWNED,
    /** The staff did not choose where the teleport arrives. */
    TRAVEL_NO_ARRIVAL,
    /** The player fights or is infected. */
    TRAVEL_BUSY,
    /** The player used the teleport a short time ago. */
    TRAVEL_COOLDOWN,
    /** The staff added a zone. */
    STAFF_CREATED,
    /** The staff removed a zone. */
    STAFF_DELETED,
    /** The staff changed a value. */
    STAFF_CHANGED,
    /** The staff chose where the teleport arrives. */
    STAFF_ARRIVAL,
    /** The zone already exists. */
    STAFF_EXISTS,
    /** The zone does not exist. */
    STAFF_UNKNOWN,
    /** The name of a new zone is not valid. */
    STAFF_NAME_INVALID,
    /** The value does not exist. */
    STAFF_UNKNOWN_VALUE,
    /** The number is too small. */
    STAFF_TOO_SMALL;

    @Override
    public String path()
    {
        return "zone." + name().toLowerCase(Locale.ROOT).replaceFirst("_", ".").replace('_', '-');
    }

    /**
     * Insert the name of a zone.
     *
     * @param _zone the zone
     * @return the placeholder {@code zone}
     */
    static TagResolver zone(Zone _zone)
    {
        return Placeholder.unparsed("zone", _zone.name());
    }
}
