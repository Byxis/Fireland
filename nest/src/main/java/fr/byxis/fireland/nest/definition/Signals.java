package fr.byxis.fireland.nest.definition;

import io.papermc.paper.math.BlockPosition;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * Where a block of redstone starts the command blocks of the map.
 *
 * @param reset        closes the doors and puts the rooms back
 * @param start        starts the first room
 * @param solo         announces the size of the group, or null if the map does not use it
 * @param difficulties one position for each difficulty, or none if the map does not use them
 */
public record Signals(BlockPosition reset, BlockPosition start, @Nullable BlockPosition solo,
                      List<BlockPosition> difficulties)
{
    /** The number of difficulties. */
    public static final int DIFFICULTIES = 3;

    /**
     * Copy the positions.
     */
    public Signals
    {
        difficulties = List.copyOf(difficulties);
    }
}
