package fr.byxis.fireland.faction.bunker;

import java.util.Optional;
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
     *
     * @param _bunker the bunker
     * @return where the players arrive, or empty if nothing could be built
     */
    Optional<Location> build(Bunker _bunker);

    /**
     * Load the ground of a place in the background, because the first paste stops the server while it creates it.
     *
     * @param _place the number of the place
     */
    void prepare(int _place);

    /**
     * Empty the place of a bunker.
     *
     * @param _bunker the bunker
     */
    void erase(Bunker _bunker);
}
