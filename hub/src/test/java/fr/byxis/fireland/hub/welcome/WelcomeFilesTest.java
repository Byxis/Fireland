package fr.byxis.fireland.hub.welcome;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.config.ConfigurationFile;
import fr.byxis.fireland.core.message.Language;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WelcomeFilesTest
{
    private static final ClassLoader RESOURCES = WelcomeFilesTest.class.getClassLoader();

    @TempDir
    private Path m_folder;

    private String rules(Language _language)
    {
        return PlainTextComponentSerializer.plainText().serialize(Rules.load(m_folder, RESOURCES).text(_language));
    }

    @Test
    void numbersTheShippedRulesInEachLanguage()
    {
        assertTrue(rules(Language.FRENCH).startsWith("1. Restez respectueux"));
        assertTrue(rules(Language.FRENCH).contains("\n\n13. Le serveur est en bêta"));
        assertTrue(rules(Language.ENGLISH).contains("\n\n13. The server is in beta"));
    }

    @ParameterizedTest
    @CsvSource({"rules: []", "'rules: [\"Only one\"]'"})
    void refusesAFileWithoutTheSameRulesAsTheOthers(String _content) throws IOException
    {
        Files.writeString(m_folder.resolve("rules_en.yml"), _content);

        assertTrue(assertThrows(IllegalStateException.class, () -> Rules.load(m_folder, RESOURCES))
                .getMessage().contains("rules_en.yml"));
    }

    @Test
    void readsTheShippedSettings()
    {
        assertEquals(new WelcomeSettings(1, 16, Duration.ofMinutes(8)),
                WelcomeSettings.from(ConfigurationFile.load(m_folder, "hub.yml", RESOURCES)));
    }

    @ParameterizedTest
    @CsvSource({"rules-version, 0", "minimum-age, -1", "minutes-to-answer, 0", "minutes-to-answer, 10"})
    void refusesAWrongNumber(String _key, int _value)
    {
        YamlConfiguration file = ConfigurationFile.load(m_folder, "hub.yml", RESOURCES);
        file.set("welcome." + _key, _value);

        assertTrue(assertThrows(IllegalStateException.class, () -> WelcomeSettings.from(file))
                .getMessage().contains(_key));
    }

    @Test
    void refusesAText()
    {
        YamlConfiguration file = ConfigurationFile.load(m_folder, "hub.yml", RESOURCES);
        file.set("welcome.minimum-age", "sixteen");

        assertThrows(IllegalStateException.class, () -> WelcomeSettings.from(file));
    }
}
