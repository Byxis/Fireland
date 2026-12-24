package fr.byxis.fireland.faction.bunker;

import java.util.function.BiConsumer;
import org.bukkit.Location;

/**
 * The chunks where a bunker will stand. Creating new ones takes seconds, so they are loaded before a paste needs them.
 */
final class SiteGround
{
    /** A little more than the schematics around their entrance. A larger one loads the rest when it is pasted. */
    private static final int RADIUS = 5;
    private static final int CHUNK_BITS = 4;

    private SiteGround()
    {
    }

    /**
     * Load the chunks around an entrance.
     *
     * @param _entrance where the players will arrive
     * @param _loader   loads a chunk from its two numbers
     */
    static void load(Location _entrance, BiConsumer<Integer, Integer> _loader)
    {
        int centerX = _entrance.getBlockX() >> CHUNK_BITS;
        int centerZ = _entrance.getBlockZ() >> CHUNK_BITS;
        for (int x = centerX - RADIUS; x <= centerX + RADIUS; x++)
        {
            for (int z = centerZ - RADIUS; z <= centerZ + RADIUS; z++)
            {
                _loader.accept(x, z);
            }
        }
    }
}
