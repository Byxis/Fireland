package fr.byxis.fireland.world.door;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.type.Door;

/**
 * An iron door of the map, simple or double.
 *
 * @param leaves the lower block of each leaf
 */
public record IronDoor(Set<Block> leaves)
{
    private static final List<BlockFace> SIDES = List.of(BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST);

    /**
     * Copy the collection.
     */
    public IronDoor
    {
        leaves = Set.copyOf(leaves);
    }

    /**
     * Find the door that a reader opens. It touches the wall that holds the reader. When there is none, it touches another
     * block beside the reader.
     *
     * @param _reader the block of the reader
     * @return the door, or empty if there is none
     */
    public static Optional<IronDoor> near(Block _reader)
    {
        return Stream.concat(wallOf(_reader).stream(), beside(_reader))
                .filter(block -> block.getType().isSolid())
                .flatMap(wall -> Stream.concat(Stream.of(wall), beside(wall)))
                .filter(IronDoor::isIronDoor)
                .findFirst()
                .map(IronDoor::of);
    }

    /**
     * Open or close the door. A leaf that was broken stays broken.
     *
     * @param _leaf   the lower block of the leaf
     * @param _isOpen whether the players can go through
     */
    static void move(Block _leaf, boolean _isOpen)
    {
        Stream.of(_leaf, _leaf.getRelative(BlockFace.UP)).filter(IronDoor::isIronDoor).forEach(half ->
        {
            Door door = (Door) half.getBlockData();
            door.setOpen(_isOpen);
            half.setBlockData(door, false);
        });
    }

    private static Optional<Block> wallOf(Block _reader)
    {
        return _reader.getBlockData() instanceof Directional reader
                ? Optional.of(_reader.getRelative(reader.getFacing().getOppositeFace()))
                : Optional.empty();
    }

    private static Stream<Block> beside(Block _block)
    {
        return SIDES.stream().map(_block::getRelative);
    }

    private static boolean isIronDoor(Block _block)
    {
        return _block.getType() == Material.IRON_DOOR;
    }

    private static IronDoor of(Block _half)
    {
        Door door = (Door) _half.getBlockData();
        Block lower = door.getHalf() == Bisected.Half.TOP ? _half.getRelative(BlockFace.DOWN) : _half;
        Set<Block> leaves = new HashSet<>(Set.of(lower));
        otherLeaf(lower, door).ifPresent(leaves::add);
        return new IronDoor(leaves);
    }

    private static Optional<Block> otherLeaf(Block _lower, Door _door)
    {
        BlockFace right = SIDES.get((SIDES.indexOf(_door.getFacing()) + 1) % SIDES.size());
        BlockFace left = right.getOppositeFace();
        Stream<BlockFace> sides = _door.getHinge() == Door.Hinge.LEFT ? Stream.of(right, left) : Stream.of(left, right);
        return sides.map(_lower::getRelative)
                .filter(block -> isIronDoor(block) && block.getBlockData() instanceof Door other
                        && other.getHalf() == Bisected.Half.BOTTOM && other.getFacing() == _door.getFacing())
                .findFirst();
    }
}
