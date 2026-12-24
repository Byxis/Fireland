package fr.byxis.fireland.hub.language;

import fr.byxis.fireland.core.message.Language;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

/**
 * What a player asked for with {@code /language}.
 */
public enum LanguageChoice
{
    /** Always French. */
    FRENCH(Language.FRENCH.code(), Language.FRENCH),
    /** Always English. */
    ENGLISH(Language.ENGLISH.code(), Language.ENGLISH),
    /** The language of the game, even when it changes. */
    AUTOMATIC("auto", null);

    private final String m_word;
    private final @Nullable Language m_language;

    LanguageChoice(String _word, @Nullable Language _language)
    {
        this.m_word = _word;
        this.m_language = _language;
    }

    /**
     * Get the word that a player types.
     *
     * @return the word, such as {@code fr}
     */
    public String word()
    {
        return m_word;
    }

    /**
     * Get the chosen language.
     *
     * @return the language, or nothing if the one of the game decides
     */
    public Optional<Language> language()
    {
        return Optional.ofNullable(m_language);
    }
}
