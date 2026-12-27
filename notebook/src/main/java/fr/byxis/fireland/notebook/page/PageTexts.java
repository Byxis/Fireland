package fr.byxis.fireland.notebook.page;

import fr.byxis.fireland.common.config.FileSection;
import fr.byxis.fireland.core.message.Language;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The texts of every page, in one file for each language.
 */
public final class PageTexts
{
    private static final String TITLE = "title";
    private static final String TEXT = "text";
    private static final String LETTER = "letter";

    private final Map<Language, Map<String, PageText>> m_texts = new EnumMap<>(Language.class);

    private PageTexts()
    {
    }

    /**
     * Read the files from the folder of the plugin, and create them if they do not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped files
     * @param _pages     the pages that need a text
     * @return the texts
     * @throws IllegalStateException if a page has no text in one language, or a creature or a guide has not one sentence for each
     *                               threshold or line. A nest has only a title, because its sentences say where the player stands
     */
    public static PageTexts load(Path _folder, ClassLoader _resources, Pages _pages)
    {
        PageTexts texts = new PageTexts();
        for (Language language : Language.values())
        {
            FileSection file = FileSection.load(_folder, "notebook_" + language.code() + ".yml", _resources);
            Map<String, PageText> read = new HashMap<>();
            _pages.all().forEach(page -> read.put(page.name(), readText(page, file.section(page.name()))));
            texts.m_texts.put(language, read);
        }
        return texts;
    }

    /**
     * Get the text of a page.
     *
     * @param _page     the page
     * @param _language the language of the reader
     * @return the text
     */
    public PageText of(Page _page, Language _language)
    {
        return m_texts.get(_language).get(_page.name());
    }

    private static PageText readText(Page _page, FileSection _text)
    {
        boolean isNest = _page instanceof NestPage;
        _text.allowOnly(isNest ? new String[] {TITLE, LETTER} : new String[] {TITLE, TEXT, LETTER});
        List<String> lines = isNest ? List.of() : _text.texts(TEXT);
        _text.check(!(_page instanceof CreaturePage || _page instanceof GuidePage) || lines.size() == _page.total(), TEXT,
                "must have one sentence for each threshold or line of notebook.yml, so " + _page.total());
        return new PageText(_text.requiredText(TITLE), lines, _text.text(LETTER).orElse(""));
    }
}
