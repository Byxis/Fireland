package fr.byxis.fireland.progression.quest;

import fr.byxis.fireland.common.config.FileSection;
import fr.byxis.fireland.common.place.BlockPlace;
import fr.byxis.fireland.core.message.Language;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/**
 * The title and the description of every quest, in one file for each language.
 */
public final class QuestTexts
{
    private static final String TITLE = "title";
    private static final String DESCRIPTION = "description";

    private final Map<Language, Map<String, Text>> m_texts = new EnumMap<>(Language.class);

    private QuestTexts()
    {
    }

    /**
     * Read the files from the folder of the plugin, and create them if they do not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped files
     * @param _book      the quests that need a text
     * @return the texts
     * @throws IllegalStateException if a quest has no text in one language
     */
    public static QuestTexts load(Path _folder, ClassLoader _resources, QuestBook _book)
    {
        QuestTexts texts = new QuestTexts();
        for (Language language : Language.values())
        {
            FileSection file = FileSection.load(_folder, "quests_" + language.code() + ".yml", _resources);
            Map<String, Text> read = new HashMap<>();
            _book.ids().forEach(id -> read.put(id, readText(file.section(id))));
            texts.m_texts.put(language, read);
        }
        return texts;
    }

    /**
     * Get the title of a quest.
     *
     * @param _quest    the quest
     * @param _language the language of the player
     * @return the title
     */
    public Component title(Quest _quest, Language _language)
    {
        return MiniMessage.miniMessage().deserialize(find(_quest, _language).title());
    }

    /**
     * Get what a quest asks for.
     *
     * @param _quest    the quest
     * @param _language the language of the player
     * @return the description, with the amount or the place of the quest
     */
    public Component description(Quest _quest, Language _language)
    {
        return MiniMessage.miniMessage().deserialize(find(_quest, _language).description(), values(_quest));
    }

    private Text find(Quest _quest, Language _language)
    {
        return m_texts.get(_language).get(_quest.id());
    }

    private static Text readText(FileSection _text)
    {
        _text.allowOnly(TITLE, DESCRIPTION);
        return new Text(_text.requiredText(TITLE), _text.requiredText(DESCRIPTION));
    }

    private static TagResolver values(Quest _quest)
    {
        TagResolver amount = Formatter.number("amount", _quest.objective().target());
        if (_quest.objective() instanceof PlaceObjective objective)
        {
            BlockPlace place = objective.place();
            return TagResolver.resolver(amount, Formatter.number("x", place.x()), Formatter.number("y", place.y()),
                    Formatter.number("z", place.z()));
        }
        return amount;
    }

    private record Text(String title, String description)
    {
    }
}
