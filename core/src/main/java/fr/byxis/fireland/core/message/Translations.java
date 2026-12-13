package fr.byxis.fireland.core.message;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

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
     * Load the message files from the folder of the plugin, and create the ones that do not exist.
     * A key missing from a file, for example after an update, keeps the text shipped with the plugin.
     *
     * @param _plugin the plugin that ships the message files
     * @return the texts
     */
    public static Translations load(Plugin _plugin)
    {
        Map<Language, YamlConfiguration> texts = new EnumMap<>(Language.class);
        for (Language language : Language.values())
        {
            File file = new File(_plugin.getDataFolder(), language.fileName());
            if (!file.exists())
            {
                _plugin.saveResource(language.fileName(), false);
            }
            YamlConfiguration text = YamlConfiguration.loadConfiguration(file);
            text.setDefaults(readShipped(_plugin, language));
            texts.put(language, text);
        }
        return new Translations(texts);
    }

    private static YamlConfiguration readShipped(Plugin _plugin, Language _language)
    {
        try (InputStream stream = _plugin.getResource(_language.fileName()))
        {
            if (stream == null)
            {
                throw new IllegalStateException("The plugin does not contain " + _language.fileName());
            }
            return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
        catch (IOException e)
        {
            throw new UncheckedIOException("Could not read " + _language.fileName(), e);
        }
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
