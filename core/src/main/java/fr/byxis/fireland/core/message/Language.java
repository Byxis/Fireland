package fr.byxis.fireland.core.message;

import java.util.Locale;

/**
 * A language the plugin is written in.
 */
public enum Language
{
    /** The first language of the server, used when a text has no translation. */
    FRENCH("fr"),
    /** The language of every player whose game is not in French. */
    ENGLISH("en");

    private final String m_code;

    Language(String _code)
    {
        this.m_code = _code;
    }

    /**
     * Choose the language for a game language. French stays in French, everything else is shown in English.
     *
     * @param _locale the language of the game
     * @return the closest language
     */
    public static Language of(Locale _locale)
    {
        return FRENCH.m_code.equals(_locale.getLanguage()) ? FRENCH : ENGLISH;
    }

    /**
     * Get the short name of the language, which ends the name of the files written in it.
     *
     * @return the code, such as fr
     */
    public String code()
    {
        return m_code;
    }

    /**
     * Get the name of the file that holds the texts of this language.
     *
     * @return the file name
     */
    public String fileName()
    {
        return "messages_" + m_code + ".yml";
    }
}
