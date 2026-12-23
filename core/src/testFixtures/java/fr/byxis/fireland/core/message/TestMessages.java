package fr.byxis.fireland.core.message;

import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Give the tests messages without any file. Each text is the path of its key, which is easy to check.
 * This class contains no test.
 */
public final class TestMessages
{
    private TestMessages()
    {
    }

    /**
     * Create the messages.
     *
     * @return messages where each text is the path of its key
     */
    public static Messages create()
    {
        return create(new YamlConfiguration());
    }

    /**
     * Create messages with texts, to test what the placeholders give.
     *
     * @param _texts the texts of both languages. A missing one is the path of its key
     * @return the messages
     */
    public static Messages create(YamlConfiguration _texts)
    {
        return new Messages(new Translations(Map.of(Language.FRENCH, _texts, Language.ENGLISH, _texts)), new Languages());
    }
}
