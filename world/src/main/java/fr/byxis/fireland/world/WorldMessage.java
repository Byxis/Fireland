package fr.byxis.fireland.world;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the world module.
 */
public enum WorldMessage implements MessageKey
{
    /** An ordinary night starts. */
    NIGHTFALL("night.nightfall"),
    /** A night of blood moon starts. */
    BLOOD_MOON("night.blood-moon"),
    /** The night is over. */
    SUNRISE("night.sunrise"),
    /** The player hears the ambient sounds again. */
    AMBIENT_SOUNDS_ON("ambient-sounds.on"),
    /** The player no longer hears the ambient sounds. */
    AMBIENT_SOUNDS_OFF("ambient-sounds.off"),
    /** A player was sent to a safe zone by the command. */
    SAFE_ZONE_SENT("safe-zone.sent"),
    /** The game refused to move the player. */
    SAFE_ZONE_NOT_SENT("safe-zone.not-sent"),
    /** The level of the player is too low for this door. */
    DOOR_LEVEL("door.level"),
    /** The player does not hold the pass of this door. */
    DOOR_PASS_NEEDED("door.pass-needed"),
    /** The player holds the pass of another door. */
    DOOR_WRONG_PASS("door.wrong-pass"),
    /** The reader asks for an empty hand. */
    DOOR_HAND_NEEDED("door.hand-needed"),
    /** The door refuses a player in combat. */
    DOOR_IN_COMBAT("door.in-combat"),
    /** The door refuses an infected player. */
    DOOR_INFECTED("door.infected"),
    /** The title of the menu of the heliport, which is a texture. */
    HELIPORT_TITLE("heliport.title"),
    /** The price of a destination. */
    HELIPORT_PRICE("heliport.price"),
    /** The player arrived and paid. */
    HELIPORT_PAID("heliport.paid"),
    /** The player has less money than the price. */
    HELIPORT_NOT_ENOUGH_MONEY("heliport.not-enough-money"),
    /** The helicopter refuses a player in combat. */
    HELIPORT_IN_COMBAT("heliport.in-combat"),
    /** The helicopter refuses an infected player. */
    HELIPORT_INFECTED("heliport.infected"),
    /** The world of the destination is not loaded. */
    HELIPORT_CLOSED("heliport.closed"),
    /** The title of the book that shows a note. */
    NOTE_TITLE("note.title"),
    /** What a note without a text says. */
    NOTE_UNREADABLE("note.unreadable"),
    /** The title of the window where the staff writes a note. */
    NOTE_EDIT_TITLE("note.edit-title"),
    /** The name of the French text in the window. */
    NOTE_FRENCH("note.french"),
    /** The name of the English text in the window. */
    NOTE_ENGLISH("note.english"),
    /** The name of the note in the window, for the other modules. */
    NOTE_NAME("note.name"),
    /** The button that keeps the texts. */
    NOTE_SAVE("note.save"),
    /** The button that closes the window without a change. */
    NOTE_CANCEL("note.cancel"),
    /** The texts are stored. */
    NOTE_SAVED("note.saved"),
    /** The change could not be stored. */
    NOTE_NOT_SAVED("note.not-saved"),
    /** The staff member does not look at a note. */
    NOTE_NOT_FOUND("note.not-found"),
    /** The player clicks on a stash without the shovel. */
    STASH_SHOVEL_NEEDED("stash.shovel-needed"),
    /** Another player already digs this stash. */
    STASH_BUSY("stash.busy"),
    /** How much of the digging is done. */
    STASH_PROGRESS("stash.progress"),
    /** The player moved or changed the item in their hand. */
    STASH_INTERRUPTED("stash.interrupted"),
    /** The staff member added a stash. */
    STASH_CREATED("stash.created"),
    /** The staff member does not look at a block. */
    STASH_NO_BLOCK("stash.no-block"),
    /** Where the nearest stash is. */
    STASH_NEAREST("stash.nearest"),
    /** The world has no stash. */
    STASH_NONE("stash.none"),
    /** A drop is about to appear. */
    ENVOY_SOON("envoy.soon"),
    /** The drop of the evening appeared. */
    ENVOY_APPEARED("envoy.appeared"),
    /** The big drop appeared. */
    ENVOY_BIG_APPEARED("envoy.big-appeared"),
    /** The title of the inventory of a drop. */
    ENVOY_TITLE("envoy.title"),
    /** The level of the player is too low to open a drop. */
    ENVOY_LEVEL("envoy.level"),
    /** The staff member does not look at a block. */
    ENVOY_NO_BLOCK("envoy.no-block"),
    /** A place was added. */
    ENVOY_PLACE_ADDED("envoy.place-added"),
    /** The place is already in the list. */
    ENVOY_PLACE_KNOWN("envoy.place-known"),
    /** A place was removed. */
    ENVOY_PLACE_REMOVED("envoy.place-removed"),
    /** One place of the list. */
    ENVOY_PLACE_LISTED("envoy.place-listed"),
    /** There is no place. */
    ENVOY_NO_PLACE("envoy.no-place"),
    /** No drop could appear. */
    ENVOY_NOT_STARTED("envoy.not-started");

    private final String m_path;

    WorldMessage(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
