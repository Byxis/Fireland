package fr.byxis.fireland.hub.welcome;

import fr.byxis.fireland.core.message.MessageKey;
import java.util.Locale;

/**
 * A button of a window of the first connection.
 */
public enum WelcomeAnswer implements MessageKey
{
    /** Read the texts in French. */
    FRENCH,
    /** Read the texts in English. */
    ENGLISH,
    /** Accept the rules. */
    ACCEPT,
    /** Refuse the rules. */
    REFUSE,
    /** The player has the minimum age. */
    OLD_ENOUGH,
    /** The player does not have the minimum age. */
    TOO_YOUNG,
    /** Go back to the question about the age. */
    BACK,
    /** Confirm not to have the minimum age. */
    CONFIRM;

    /**
     * Get the short name of the answer, which the game of the player sends back.
     *
     * @return the name, in lower case
     */
    public String id()
    {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    @Override
    public String path()
    {
        return "welcome.button." + id();
    }
}
