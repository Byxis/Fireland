package fr.byxis.fireland.hub.profile;

import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;

/**
 * A line of the list of the survivors.
 *
 * @param player   the survivor
 * @param name     their name
 * @param isOnline true if the reader can see them on the server
 * @param bounty   the money offered for them, or 0
 * @param faction  the name of their faction
 */
public record Survivor(UUID player, String name, boolean isOnline, long bounty, Optional<String> faction)
{
    /** The wanted players who are connected come first, from the largest bounty, then the others, then the absent. */
    public static final Comparator<Survivor> LIST_ORDER = Comparator.comparing((Survivor survivor) -> !survivor.isOnline())
            .thenComparing(survivor -> survivor.isOnline() ? -survivor.bounty() : 0L)
            .thenComparing(Survivor::name, String.CASE_INSENSITIVE_ORDER);

    /**
     * Tell whether the list shows this survivor as wanted.
     *
     * @return true for a connected survivor with a bounty
     */
    public boolean isHunted()
    {
        return isOnline && bounty > 0;
    }
}
