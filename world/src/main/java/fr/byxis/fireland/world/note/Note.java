package fr.byxis.fireland.world.note;

import fr.byxis.fireland.core.message.Language;
import java.text.Normalizer;
import java.util.Locale;

/**
 * The text of a note, in each language, and the name that the other modules know it by. Two notes with the same name are two
 * copies of one paper.
 *
 * @param french  the French text, empty if there is none
 * @param english the English text, empty if there is none
 * @param name    small letters, digits and dashes, empty if nothing follows this note
 */
public record Note(String french, String english, String name)
{
    /** A note without a text. */
    public static final Note EMPTY = new Note("", "", "");

    private static final String ACCENTS = "\\p{M}";
    private static final String BETWEEN_WORDS = "[^a-z0-9]+";
    private static final String DASHES_AROUND = "^-|-$";

    /**
     * Remove the spaces around the texts, and write the name in its only accepted form.
     */
    public Note
    {
        french = french.strip();
        english = english.strip();
        name = nameFrom(name);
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

    private static String nameFrom(String _name)
    {
        return Normalizer.normalize(_name, Normalizer.Form.NFD)
                .replaceAll(ACCENTS, "")
                .toLowerCase(Locale.ROOT)
                .replaceAll(BETWEEN_WORDS, "-")
                .replaceAll(DASHES_AROUND, "");
    }
}
