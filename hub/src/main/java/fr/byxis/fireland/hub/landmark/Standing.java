package fr.byxis.fireland.hub.landmark;

import java.util.Collection;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.NumberConversions;

/**
 * Tells if a player who arrives somewhere is neither in a wall nor above a hole.
 *
 * @param place  where the feet of the player are
 * @param shapes gives the hard parts of a block, from its corner
 */
public record Standing(Location place, Shapes shapes) implements Predicate<Blocks>
{
    private static final double HALF_WIDTH = 0.29;
    private static final double HEIGHT = 1.79;
    private static final double FEET = 0.01;
    /** A player falls from this height without being hurt. */
    private static final int SAFE_FALL = 3;

    /**
     * Copy the place, which can change.
     */
    public Standing
    {
        place = place.clone();
    }

    /**
     * Get the place.
     *
     * @return a copy of the place
     */
    @Override
    public Location place()
    {
        return place.clone();
    }

    @Override
    public boolean test(Blocks _blocks)
    {
        BoundingBox body = around(place.getY() + FEET, place.getY() + HEIGHT);
        return !touches(_blocks, body) && touches(_blocks, around(place.getY() - SAFE_FALL, place.getY() + FEET));
    }

    private BoundingBox around(double _bottom, double _top)
    {
        return new BoundingBox(place.getX() - HALF_WIDTH, _bottom, place.getZ() - HALF_WIDTH, place.getX() + HALF_WIDTH, _top,
                place.getZ() + HALF_WIDTH);
    }

    private boolean touches(Blocks _blocks, BoundingBox _box)
    {
        for (int x = floor(_box.getMinX()); x <= floor(_box.getMaxX()); x++)
        {
            for (int z = floor(_box.getMinZ()); z <= floor(_box.getMaxZ()); z++)
            {
                for (int y = floor(_box.getMinY()) - 1; y <= floor(_box.getMaxY()); y++)
                {
                    if (isHard(_blocks.at(x, y, z), new Location(place.getWorld(), x, y, z), _box))
                    {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean isHard(BlockData _block, Location _corner, BoundingBox _box)
    {
        if (_block.getMaterial() == Material.WATER)
        {
            return new BoundingBox(0, 0, 0, 1, 1, 1).shift(_corner).overlaps(_box) && _box.getMaxY() <= place.getY() + FEET;
        }
        return shapes.of(_block, _corner).stream().anyMatch(part -> part.clone().shift(_corner).overlaps(_box));
    }

    private static int floor(double _value)
    {
        return NumberConversions.floor(_value);
    }

    /**
     * Gives the hard parts of the blocks.
     */
    @FunctionalInterface
    public interface Shapes
    {
        /** The shapes of the game. */
        Shapes GAME = (block, corner) -> block.getCollisionShape(corner).getBoundingBoxes();

        /**
         * Get the hard parts of a block.
         *
         * @param _block  the block
         * @param _corner where it is
         * @return the boxes, from the corner of the block
         */
        Collection<BoundingBox> of(BlockData _block, Location _corner);
    }
}
