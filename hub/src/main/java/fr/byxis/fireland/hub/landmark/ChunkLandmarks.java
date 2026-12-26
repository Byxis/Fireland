package fr.byxis.fireland.hub.landmark;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemFrame;

/**
 * Finds the landmarks that no file lists: they are only in the chunks of the real map.
 */
public class ChunkLandmarks
{
    private final Function<ItemFrame, Optional<String>> m_nests;

    /**
     * Create the search.
     *
     * @param _nests gives the nest that a frame opens
     */
    public ChunkLandmarks(Function<ItemFrame, Optional<String>> _nests)
    {
        this.m_nests = _nests;
    }

    /**
     * Find the landmarks of a chunk of the real map. Call it on the main thread.
     *
     * @param _chunk the chunk, with its entities
     * @return the landmarks
     */
    public List<Landmark> in(Chunk _chunk)
    {
        return Stream.concat(nestsAmong(List.of(_chunk.getEntities())),
                containersAmong(Stream.of(_chunk.getTileEntities(false)))).toList();
    }

    /**
     * Find the entrances of the nests.
     *
     * @param _entities the entities of a chunk
     * @return the landmarks
     */
    Stream<Landmark> nestsAmong(List<Entity> _entities)
    {
        return _entities.stream().filter(ItemFrame.class::isInstance).map(ItemFrame.class::cast)
                .flatMap(frame -> m_nests.apply(frame).map(nest -> entrance(frame, nest)).stream());
    }

    private static Landmark entrance(ItemFrame _frame, String _nest)
    {
        Block place = _frame.getLocation().getBlock();
        Block wall = place.getRelative(_frame.getAttachedFace());
        int x = wall.getX();
        int y = wall.getY();
        int z = wall.getZ();
        return new Landmark(LandmarkKind.NEST, _nest, place.getX(), place.getY(), place.getZ(),
                blocks -> blocks.at(x, y, z).getMaterial().isSolid());
    }

    /**
     * Find the containers with items.
     *
     * @param _blocks the blocks of a chunk that keep something
     * @return the landmarks
     */
    static Stream<Landmark> containersAmong(Stream<BlockState> _blocks)
    {
        return _blocks.filter(block -> block instanceof Container container && !container.getInventory().isEmpty())
                .map(ChunkLandmarks::container);
    }

    private static Landmark container(BlockState _block)
    {
        Material type = _block.getType();
        return new Landmark(LandmarkKind.CONTAINER, type.getKey().getKey(), _block.getX(), _block.getY(), _block.getZ(),
                sameBlock(_block.getX(), _block.getY(), _block.getZ(), type));
    }

    /**
     * Ask for a type of block at a place.
     *
     * @param _x    the place from the west to the east
     * @param _y    the height
     * @param _z    the place from the north to the south
     * @param _type the type
     * @return the need of the landmark
     */
    static Predicate<Blocks> sameBlock(int _x, int _y, int _z, Material _type)
    {
        return blocks -> blocks.at(_x, _y, _z).getMaterial() == _type;
    }
}
