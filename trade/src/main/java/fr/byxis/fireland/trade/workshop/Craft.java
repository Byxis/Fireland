package fr.byxis.fireland.trade.workshop;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

/**
 * An item in progress. It continues while the server is off. Its dates are exact to the millisecond, like in the
 * database.
 *
 * @param id          its number, so two items started together are not mixed up
 * @param recipe      the identifier of the recipe
 * @param materials   what it cost, given back if the recipe is removed during the work
 * @param startedAt   when it started
 * @param readyAt     when it can be taken
 * @param isProtected whether a token removed the risk to break
 */
public record Craft(UUID id, String recipe, Map<String, Integer> materials, Instant startedAt, Instant readyAt, boolean isProtected)
{
    /**
     * Create an item in progress.
     */
    public Craft
    {
        materials = Map.copyOf(materials);
        startedAt = startedAt.truncatedTo(ChronoUnit.MILLIS);
        readyAt = readyAt.truncatedTo(ChronoUnit.MILLIS);
    }

    /**
     * Start an item.
     *
     * @param _recipe    the recipe
     * @param _startedAt the current date
     * @param _readyAt   when it can be taken
     * @return the item, with a new number
     */
    public static Craft start(Recipe _recipe, Instant _startedAt, Instant _readyAt)
    {
        return new Craft(UUID.randomUUID(), _recipe.item(), _recipe.materials(), _startedAt, _readyAt, false);
    }

    /**
     * Tell if the item can be taken.
     *
     * @param _now the current date
     * @return whether it is ready
     */
    public boolean isReady(Instant _now)
    {
        return !readyAt.isAfter(_now);
    }

    /**
     * Make the item ready sooner, and remove its risk to break.
     *
     * @param _saved the time to remove
     * @return the protected item
     */
    public Craft protect(Duration _saved)
    {
        return new Craft(id, recipe, materials, startedAt, readyAt.minus(_saved), true);
    }
}
