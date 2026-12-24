package fr.byxis.fireland.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FactionNameTest
{
    @ParameterizedTest
    @ValueSource(strings = {"Loups", "Les_Loups-2.0", "Éclaireurs", "abc", "ABCDEFGHIJKLMNOP", "Ça.ira"})
    void acceptsLettersAccentsDigitsAndSomeSigns(String _name)
    {
        assertEquals(_name, FactionName.parse(_name).orElseThrow().text());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "ab", "ABCDEFGHIJKLMNOPQ", "Les Loups", "§4Loups", "<red>Loups", "Loups!", "Лупс", "狼狼狼",
            "a\nbc", "Loups\u200B", "z\u0301\u0302abc"})
    void refusesTheRest(String _name)
    {
        assertTrue(FactionName.parse(_name).isEmpty());
    }

    @Test
    void capitalsAndAccentsDoNotMakeAnotherName()
    {
        assertEquals(FactionName.keyOf("éclair"), FactionName.keyOf("ECLAIR"));
        assertEquals(FactionName.parse("Éclair").orElseThrow().key(), FactionName.parse("E\u0301clair").orElseThrow().key());
    }

    @Test
    void anAccentWrittenApartCountsForNothingInTheLength()
    {
        assertEquals("ÉÉÉÉÉÉÉÉÉÉÉÉÉÉÉÉ", FactionName.parse("E\u0301".repeat(16)).orElseThrow().text());
    }
}
