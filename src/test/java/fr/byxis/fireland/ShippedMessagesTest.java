package fr.byxis.fireland;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.CoreMessage;
import fr.byxis.fireland.core.message.Language;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ShippedMessagesTest
{
    private static YamlConfiguration load(Language _language) throws IOException
    {
        try (Reader reader = new InputStreamReader(
                ShippedMessagesTest.class.getClassLoader().getResourceAsStream(_language.fileName()),
                StandardCharsets.UTF_8))
        {
            return YamlConfiguration.loadConfiguration(reader);
        }
    }

    @Test
    void everyLanguageHasTheSameTexts() throws IOException
    {
        assertEquals(load(Language.FRENCH).getKeys(true), load(Language.ENGLISH).getKeys(true));
    }

    @Test
    void everyCoreMessageIsTranslated() throws IOException
    {
        for (CoreMessage message : CoreMessage.values())
        {
            assertTrue(load(Language.FRENCH).isString(message.path()), message.path());
        }
    }
}
