package fr.byxis.fireland.progression.nation;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.progression.ProgressionMessage;

/**
 * The texts that describe a nation.
 */
public final class NationTexts
{
    private NationTexts()
    {
    }

    /**
     * Get the name of a nation.
     *
     * @param _nation the nation
     * @return the text
     */
    public static MessageKey nameOf(Nation _nation)
    {
        return switch (_nation)
        {
            case STATE -> ProgressionMessage.NATION_STATE;
            case OUTCASTS -> ProgressionMessage.NATION_OUTCASTS;
            case NEUTRAL -> ProgressionMessage.NATION_NEUTRAL;
        };
    }

    /**
     * Get what a nation changes for its players.
     *
     * @param _nation the nation
     * @return the text
     */
    public static MessageKey descriptionOf(Nation _nation)
    {
        return switch (_nation)
        {
            case STATE -> ProgressionMessage.NATION_STATE_ABOUT;
            case OUTCASTS -> ProgressionMessage.NATION_OUTCASTS_ABOUT;
            case NEUTRAL -> ProgressionMessage.NATION_NEUTRAL_ABOUT;
        };
    }
}
