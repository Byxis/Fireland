package fr.byxis.fireland.survival.stealth;

import fr.byxis.fireland.core.message.MessageKey;
import java.util.Locale;

/**
 * The season of the server. The staff chooses it, because it follows the look of the map and not the calendar.
 */
public enum Season implements MessageKey
{
    /** Spring. */
    SPRING,
    /** Summer. */
    SUMMER,
    /** Autumn. */
    AUTUMN,
    /** Winter. */
    WINTER;

    /**
     * Get the name written in the commands and in the files.
     *
     * @return the name in lower case
     */
    public String id()
    {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * Read a name.
     *
     * @param _id the name, in any case
     * @return the season
     * @throws IllegalArgumentException if it does not exist
     */
    public static Season of(String _id)
    {
        return valueOf(_id.toUpperCase(Locale.ROOT));
    }

    @Override
    public String path()
    {
        return "season." + id();
    }
}
