package fr.byxis.fireland.hub.player;

import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.hub.language.LanguageChoice;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

/**
 * What a player answered or chose in this module.
 *
 * @param languageChoice the language they asked for, or null if they never did
 */
public record HubPlayer(@Nullable LanguageChoice languageChoice)
{
    /** A player who never answered. */
    public static final HubPlayer NEW = new HubPlayer(null);

    /**
     * Get the chosen language.
     *
     * @return the language, or nothing if the one of the game decides
     */
    public Optional<Language> language()
    {
        return Optional.ofNullable(languageChoice).flatMap(LanguageChoice::language);
    }

    /**
     * Choose another language.
     *
     * @param _choice the choice
     * @return the player with this choice
     */
    public HubPlayer withLanguage(LanguageChoice _choice)
    {
        return new HubPlayer(_choice);
    }
}
