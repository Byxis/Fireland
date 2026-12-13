package fr.byxis.fireland.core.message;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import org.bukkit.configuration.InvalidConfigurationException;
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
            texts.put(language, loadLanguage(_folder.resolve(language.fileName()), _resources));
        }
        return new Translations(texts);
    }

    private static YamlConfiguration loadLanguage(Path _file, ClassLoader _resources)
    {
        String name = _file.getFileName().toString();
        try (InputStream stream = _resources.getResourceAsStream(name))
        {
            if (stream == null)
            {
                throw new IllegalStateException("The plugin does not contain " + name);
            }
            byte[] shipped = stream.readAllBytes();
            if (Files.notExists(_file))
            {
                Files.createDirectories(_file.getParent());
                Files.write(_file, shipped);
            }
            YamlConfiguration texts = parse(Files.readString(_file), name);
            texts.setDefaults(parse(new String(shipped, StandardCharsets.UTF_8), name));
            return texts;
        }
        catch (IOException e)
        {
            throw new UncheckedIOException("Could not read " + name, e);
        }
    }

    private static YamlConfiguration parse(String _content, String _name)
    {
        YamlConfiguration texts = new YamlConfiguration();
        try
        {
            texts.loadFromString(_content);
        }
        catch (InvalidConfigurationException e)
        {
            throw new IllegalStateException(_name + " is not valid YAML", e);
        }
        return texts;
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
