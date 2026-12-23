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
        YamlConfiguration empty = new YamlConfiguration();
        return new Messages(new Translations(Map.of(Language.FRENCH, empty, Language.ENGLISH, empty)), new Languages());
    }
}
