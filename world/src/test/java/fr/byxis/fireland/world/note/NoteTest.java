package fr.byxis.fireland.world.note;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.message.Language;
import org.junit.jupiter.api.Test;

class NoteTest
{
    @Test
    void eachReaderHasTheirLanguage()
    {
        Note note = new Note("Bonjour", "Hello");

        assertEquals("Bonjour", note.textIn(Language.FRENCH));
        assertEquals("Hello", note.textIn(Language.ENGLISH));
    }

    @Test
    void theFrenchTextReplacesAMissingEnglishOne()
    {
        assertEquals("Bonjour", new Note("Bonjour", " \n ").textIn(Language.ENGLISH));
    }

    @Test
    void blankTextsAreAnEmptyNote()
    {
        assertEquals(Note.EMPTY, new Note("  ", "\n"));
    }
}
