package fr.byxis.fireland.faction.bunker;

import java.util.Optional;
import java.util.function.Consumer;
import org.bukkit.Location;

/**
 * Places the blocks of the bunkers.
 */
public interface BunkerBuilder
{
    /**
     * Tell whether a look exists for a level.
     *
     * @param _skin  the look
     * @param _level the level of the bunker
     * @return true if it can be built
     */
    boolean has(String _skin, int _level);

    /**
     * Build a bunker over what stands at its place, unless it is already there. The default look replaces one that is missing.
     * The answer can come some seconds later, because the work is spread over the ticks.
     *
     * @param _bunker  the bunker
     * @param _onBuilt receives where the players arrive, or empty if nothing could be built
     */
    void build(Bunker _bunker, Consumer<Optional<Location>> _onBuilt);

    /**
     * Empty the place of a bunker, after the works that are already asked.
     *
     * @param _bunker the bunker
     */
    void erase(Bunker _bunker);
}
