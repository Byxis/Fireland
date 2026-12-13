package fr.byxis.fireland.core.message;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Locale;
import org.junit.jupiter.api.Test;

class LanguageTest
{
    @Test
    void keepsFrenchForEveryFrenchSpeakingCountry()
    {
        assertEquals(Language.FRENCH, Language.of(Locale.FRANCE));
        assertEquals(Language.FRENCH, Language.of(Locale.CANADA_FRENCH));
    }

    @Test
    void usesEnglishForEveryOtherLanguage()
    {
        assertEquals(Language.ENGLISH, Language.of(Locale.US));
        assertEquals(Language.ENGLISH, Language.of(Locale.GERMANY));
    }
}
