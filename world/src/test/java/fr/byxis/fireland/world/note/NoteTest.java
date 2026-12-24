package fr.byxis.fireland.world.note;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.message.Language;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class NoteTest
{
    @Test
    void eachReaderHasTheirLanguage()
    {
        Note note = new Note("Bonjour", "Hello", "");

        assertEquals("Bonjour", note.textIn(Language.FRENCH));
        assertEquals("Hello", note.textIn(Language.ENGLISH));
    }

    @Test
    void theFrenchTextReplacesAMissingEnglishOne()
    {
        assertEquals("Bonjour", new Note("Bonjour", " \n ", "").textIn(Language.ENGLISH));
    }

    @Test
    void blankTextsAreAnEmptyNote()
    {
        assertEquals(Note.EMPTY, new Note("  ", "\n", " "));
    }

    @ParameterizedTest
    @CsvSource({"plant-1,plant-1", "'  Centrale Nucléaire 2 ',centrale-nucleaire-2", "Labo : porte,labo-porte", "'---',''"})
    void aNameHasOnlyOneForm(String _written, String _name)
    {
        assertEquals(_name, new Note("Bonjour", "", _written).name());
    }
}
