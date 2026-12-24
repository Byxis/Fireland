package fr.byxis.fireland.world.door;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Door;

/**
 * Builds iron doors for the tests. This class contains no test.
 */
final class TestDoors
{
    private TestDoors()
    {
    }

    static Block build(Block _lower, BlockFace _facing, Door.Hinge _hinge)
    {
        place(_lower, _facing, _hinge, Bisected.Half.BOTTOM);
        place(_lower.getRelative(BlockFace.UP), _facing, _hinge, Bisected.Half.TOP);
        return _lower;
    }

    private static void place(Block _block, BlockFace _facing, Door.Hinge _hinge, Bisected.Half _half)
    {
        Door door = (Door) Material.IRON_DOOR.createBlockData();
        door.setFacing(_facing);
        door.setHinge(_hinge);
        door.setHalf(_half);
        _block.setBlockData(door);
    }

    static boolean isOpen(Block _lower)
    {
        boolean isOpen = isHalfOpen(_lower);
        if (isOpen != isHalfOpen(_lower.getRelative(BlockFace.UP)))
        {
            throw new IllegalStateException("The two halves do not agree");
        }
        return isOpen;
    }

    private static boolean isHalfOpen(Block _half)
    {
        return ((Door) _half.getBlockData()).isOpen();
    }
}
