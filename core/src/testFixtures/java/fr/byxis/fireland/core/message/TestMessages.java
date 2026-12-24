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
        return create(new Languages());
    }

    /**
     * Create the messages for readers who can choose their language.
     *
     * @param _languages the language of each reader
     * @return messages where each text is the path of its key
     */
    public static Messages create(Languages _languages)
    {
        return create(_languages, new YamlConfiguration());
    }

    /**
     * Create the messages with some texts, the same in every language.
     *
     * @param _languages the language of each reader
     * @param _texts     the texts by the path of their key. Another text is the path of its key
     * @return the messages
     */
    public static Messages create(Languages _languages, YamlConfiguration _texts)
    {
        return new Messages(new Translations(Map.of(Language.FRENCH, _texts, Language.ENGLISH, _texts)), _languages);
    }
}
