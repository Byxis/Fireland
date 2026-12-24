package fr.byxis.fireland.hub.welcome;

import fr.byxis.fireland.core.config.ConfigurationFile;
import fr.byxis.fireland.core.message.Language;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.minimessage.MiniMessage;

/**
 * The rules of the server, in one file for each language.
 */
public final class Rules
{
    private static final String KEY = "rules";

    private final Map<Language, Component> m_texts = new EnumMap<>(Language.class);

    private Rules()
    {
    }

    /**
     * Read the files from the folder of the plugin, and create them if they do not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped files
     * @return the rules
     * @throws IllegalStateException if a language has no rule, or not as many as the others
     */
    public static Rules load(Path _folder, ClassLoader _resources)
    {
        Rules rules = new Rules();
        int count = 0;
        for (Language language : Language.values())
        {
            String file = "rules_" + language.code() + ".yml";
            List<String> lines = ConfigurationFile.load(_folder, file, _resources).getStringList(KEY);
            if (lines.isEmpty() || count > 0 && lines.size() != count)
            {
                throw new IllegalStateException(file + ": every language must have the same number of rules, at least one");
            }
            count = lines.size();
            rules.m_texts.put(language, number(lines));
        }
        return rules;
    }

    /**
     * Get the text of the rules.
     *
     * @param _language the language of the reader
     * @return the numbered rules, one below the other
     */
    public Component text(Language _language)
    {
        return m_texts.get(_language);
    }

    private static Component number(List<String> _lines)
    {
        List<Component> rules = new ArrayList<>();
        for (String line : _lines)
        {
            rules.add(Component.text(rules.size() + 1 + ". ").append(MiniMessage.miniMessage().deserialize(line)));
        }
        return Component.join(JoinConfiguration.separator(Component.text("\n\n")), rules);
    }
}
