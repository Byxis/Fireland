package fr.byxis.fireland.nest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.Languages;
import fr.byxis.fireland.core.message.TestMessages;
import java.time.DayOfWeek;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.identity.Identity;
import net.kyori.adventure.pointer.Pointers;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NestTextsTest
{
    private static final Audience FRENCH_GAME = new FrenchGame();

    private NestTexts m_texts;

    @BeforeEach
    void setUp()
    {
        Languages languages = new Languages();
        languages.follow(reader -> Optional.of(Language.ENGLISH));
        m_texts = new NestTexts(TestMessages.create(languages, new YamlConfiguration()));
    }

    @Test
    void theNameOfANestIsInTheChosenLanguage()
    {
        assertEquals("crypte " + Language.ENGLISH, PlainTextComponentSerializer.plainText().serialize(
                MiniMessage.miniMessage().deserialize("<nest>", m_texts.name(FRENCH_GAME, TestNests.nest("crypte")))));
    }

    @Test
    void theDaysAreInTheChosenLanguage()
    {
        assertEquals("Monday", m_texts.day(FRENCH_GAME, DayOfWeek.MONDAY));
    }

    private static class FrenchGame implements Audience
    {
        @Override
        public Pointers pointers()
        {
            return Pointers.builder().withStatic(Identity.UUID, UUID.randomUUID())
                    .withStatic(Identity.LOCALE, Locale.FRANCE).build();
        }
    }
}
