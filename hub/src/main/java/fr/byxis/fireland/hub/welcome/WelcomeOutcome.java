package fr.byxis.fireland.hub.welcome;

import fr.byxis.fireland.core.message.MessageKey;
import java.util.Locale;

/**
 * How the windows of the first connection end. Every outcome but the first one has a text, which says why the player is
 * disconnected.
 */
public enum WelcomeOutcome implements MessageKey
{
    /** The player enters the world. */
    ADMITTED,
    /** The player refused the rules. */
    RULES_REFUSED,
    /** The player is too young. */
    BLOCKED,
    /** The player did not answer in time. */
    TOO_LATE;

    @Override
    public String path()
    {
        return "welcome.outcome." + name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
