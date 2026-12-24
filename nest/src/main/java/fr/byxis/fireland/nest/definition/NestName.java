package fr.byxis.fireland.nest.definition;

import fr.byxis.fireland.core.message.Language;

/**
 * The name of a nest, as the players read it.
 *
 * @param french  the French name
 * @param english the English name
 */
public record NestName(String french, String english)
{
    /**
     * Get the name in a language.
     *
     * @param _language the language of the player
     * @return the name
     */
    public String in(Language _language)
    {
        return _language == Language.FRENCH ? french : english;
    }
}
