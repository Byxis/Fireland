package fr.byxis.fireland.world.note;

import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.block.Block;

/**
 * Where a note is on the map.
 *
 * @param world the name of the world
 * @param x     the position from west to east
 * @param y     the height
 * @param z     the position from north to south
 */
public record NotePlace(String world, int x, int y, int z)
{
    private static final Material NOTE = Material.SMALL_AMETHYST_BUD;

    /**
     * Get the place of a block, if it is a note.
     *
     * @param _block the block
     * @return the place, or empty if the block is something else
     */
    public static Optional<NotePlace> of(Block _block)
    {
        return _block.getType() == NOTE
                ? Optional.of(new NotePlace(_block.getWorld().getName(), _block.getX(), _block.getY(), _block.getZ()))
                : Optional.empty();
    }
}
