package fr.byxis.fireland.core.message;

import fr.byxis.fireland.core.config.ConfigurationFile;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * The texts of every language. A text missing from a language is shown in French.
 */
public class Translations
{
    private final Map<Language, YamlConfiguration> m_texts;

    Translations(Map<Language, YamlConfiguration> _texts)
    {
        this.m_texts = new EnumMap<>(_texts);
    }

    /**
     * Load the message files from a folder, and create the ones that do not exist.
     * A key missing from a file, for example after an update, keeps the text shipped with the plugin.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped message files
     * @return the texts
     */
    public static Translations load(Path _folder, ClassLoader _resources)
    {
        Map<Language, YamlConfiguration> texts = new EnumMap<>(Language.class);
        for (Language language : Language.values())
        {
            texts.put(language, ConfigurationFile.load(_folder, language.fileName(), _resources));
        }
        return new Translations(texts);
    }

    /**
     * Find a text in a language, or in French if it is not translated.
     *
     * @param _key      the key of the text
     * @param _language the wanted language
     * @return the text in MiniMessage format, or the path of the key if no language has it
     */
    public String find(MessageKey _key, Language _language)
    {
        String text = m_texts.get(_language).getString(_key.path());
        if (text == null)
        {
            text = m_texts.get(Language.FRENCH).getString(_key.path());
        }
        return text == null ? _key.path() : text;
    }
}
