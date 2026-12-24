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
    /** The button that keeps the texts. */
    NOTE_SAVE("note.save"),
    /** The button that closes the window without a change. */
    NOTE_CANCEL("note.cancel"),
    /** The texts are stored. */
    NOTE_SAVED("note.saved"),
    /** The change could not be stored. */
    NOTE_NOT_SAVED("note.not-saved"),
    /** The staff member does not look at a note. */
    NOTE_NOT_FOUND("note.not-found");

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
