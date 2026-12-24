package fr.byxis.fireland.hub.player;

import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.hub.language.LanguageChoice;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

/**
 * What a player answered or chose in this module. Each answer is null until they give it.
 *
 * @param languageChoice  the language they asked for
 * @param rules           the rules they accepted
 * @param age             what they said about their age
 * @param isSidebarHidden whether they hid the sidebar
 */
public record HubPlayer(@Nullable LanguageChoice languageChoice, @Nullable RulesAcceptance rules, @Nullable AgeAnswer age,
                        boolean isSidebarHidden)
{
    /** A player who never answered. */
    public static final HubPlayer NEW = new HubPlayer(null, null, null, false);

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
     * Tell if the player is too young to play.
     *
     * @return true until the staff unblocks them
     */
    public boolean isBlocked()
    {
        return age != null && !age.isOldEnough();
    }

    /**
     * Choose another language.
     *
     * @param _choice the choice
     * @return the player with this choice
     */
    public HubPlayer withLanguage(LanguageChoice _choice)
    {
        return new HubPlayer(_choice, rules, age, isSidebarHidden);
    }

    /**
     * Accept the rules.
     *
     * @param _rules what is accepted
     * @return the player who accepted
     */
    public HubPlayer withRules(RulesAcceptance _rules)
    {
        return new HubPlayer(languageChoice, _rules, age, isSidebarHidden);
    }

    /**
     * Answer about the age, or forget the answer.
     *
     * @param _age the answer, or null to ask again
     * @return the player with this answer
     */
    public HubPlayer withAge(@Nullable AgeAnswer _age)
    {
        return new HubPlayer(languageChoice, rules, _age, isSidebarHidden);
    }

    /**
     * Hide or show the sidebar.
     *
     * @param _isHidden whether to hide it
     * @return the player with this choice
     */
    public HubPlayer withSidebarHidden(boolean _isHidden)
    {
        return new HubPlayer(languageChoice, rules, age, _isHidden);
    }
}
