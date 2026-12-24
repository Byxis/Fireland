package fr.byxis.fireland.world.note;

import fr.byxis.fireland.core.message.Language;

/**
 * The text of a note, in each language.
 *
 * @param french  the French text, empty if there is none
 * @param english the English text, empty if there is none
 */
public record Note(String french, String english)
{
    /** A note without a text. */
    public static final Note EMPTY = new Note("", "");

    /**
     * Remove the spaces around the texts.
     */
    public Note
    {
        french = french.strip();
        english = english.strip();
    }

    /**
     * Get the text for a reader.
     *
     * @param _language the language of the reader
     * @return the text, which is the French one if the English one is missing
     */
    public String textIn(Language _language)
    {
        return _language == Language.ENGLISH && !english.isEmpty() ? english : french;
    }
}
