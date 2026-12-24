package fr.byxis.fireland.core.message;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.identity.Identity;
import net.kyori.adventure.pointer.Pointers;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

class LanguagesTest
{
    private static final UUID ANNA = UUID.randomUUID();
    private static final UUID BEN = UUID.randomUUID();

    private final Languages m_languages = new Languages();

    private static Audience player(UUID _uuid, Locale _locale)
    {
        return reader(Pointers.builder().withStatic(Identity.UUID, _uuid).withStatic(Identity.LOCALE, _locale).build());
    }

    private static Audience reader(Pointers _pointers)
    {
        return new Audience()
        {
            @Override
            public @NotNull Pointers pointers()
            {
                return _pointers;
            }
        };
    }

    @Test
    void readsTheLanguageOfTheGameWithoutChoice()
    {
        assertEquals(Language.FRENCH, m_languages.of(player(ANNA, Locale.CANADA_FRENCH)));
        assertEquals(Language.ENGLISH, m_languages.of(player(ANNA, Locale.GERMANY)));
    }

    @Test
    void prefersTheChoiceOfThePlayer()
    {
        m_languages.follow(player -> Optional.ofNullable(Map.of(ANNA, Language.FRENCH).get(player)));

        assertEquals(Language.FRENCH, m_languages.of(player(ANNA, Locale.UK)));
        assertEquals(Language.ENGLISH, m_languages.of(player(BEN, Locale.UK)));
    }

    @Test
    void speaksFrenchToTheConsole()
    {
        m_languages.follow(player -> Optional.of(Language.ENGLISH));

        assertEquals(Language.FRENCH, m_languages.of(reader(Pointers.empty())));
    }
}
