package fr.byxis.fireland.hub.map;

import fr.byxis.fireland.hub.landmark.Blocks;
import fr.byxis.fireland.hub.landmark.ChunkLandmarks;
import fr.byxis.fireland.hub.landmark.Landmark;
import fr.byxis.fireland.hub.landmark.LandmarkKind;
import fr.byxis.fireland.world.door.IronDoor;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

/**
 * Finds what an update would break on the real map. Call every method on the main thread. The answers also come back there.
 */
class ZoneCheck
{
    private static final int SECTION = 16;
    private static final int IN_CHUNK = 15;
    private static final int LANES = 8;

    private final Supplier<Stream<Landmark>> m_landmarks;
    private final ChunkLandmarks m_chunks;
    private final Set<Material> m_readers;

    /**
     * Create the check.
     *
     * @param _landmarks the landmarks that the modules know
     * @param _chunks    finds the ones that are only in the chunks
     * @param _readers   the blocks that open the doors
     */
    ZoneCheck(Supplier<Stream<Landmark>> _landmarks, ChunkLandmarks _chunks, Set<Material> _readers)
    {
        this.m_landmarks = _landmarks;
        this.m_chunks = _chunks;
        this.m_readers = Set.copyOf(_readers);
    }

    /**
     * Look at every landmark of a place.
     *
     * @param _copy reads the real map, at its own pace
     * @param _map  the real map
     * @param _area the place
     * @param _next the blocks after the update
     * @return the landmarks that would not work any more, later
     */
    CompletableFuture<List<Landmark>> find(WorldCopy _copy, World _map, Area _area, Blocks _next)
    {
        Blocks now = Blocks.of(_map);
        List<Landmark> known = m_landmarks.get().filter(landmark -> _area.contains(landmark.x(), landmark.z())).toList();
        List<Landmark> broken = new ArrayList<>();
        return _copy.forEachChunk(_map, _area, (chunk, part) ->
                Stream.concat(known.stream(), m_chunks.in(chunk).stream())
                        .filter(landmark -> part.contains(landmark.x(), landmark.z()) && landmark.isBrokenBy(now, _next))
                        .forEach(broken::add)).thenApply(done -> broken);
    }

    /**
     * Find the readers without a door that the builders placed.
     *
     * @param _build      the world of the builders
     * @param _map        the real map
     * @param _area       the place
     * @param _mainThread runs a task on the main thread
     * @param _background runs a task beside it
     * @return the readers that would open nothing, later
     */
    CompletableFuture<List<Landmark>> findDoors(World _build, World _map, Area _area, Executor _mainThread, Executor _background)
    {
        List<Landmark> found = new ArrayList<>();
        return WorldCopy.forEach(_area.cutByChunk(), LANES, part -> WorldCopy.load(_build, part)
                .thenApply(chunk -> chunk.getChunkSnapshot(false, false, false))
                .thenApplyAsync(chunk -> readersIn(chunk, _build, part), _background)
                .thenAcceptAsync(readers -> readers.stream().filter(reader -> isNewWithoutDoor(reader, _map))
                        .map(ZoneCheck::door).forEach(found::add), _mainThread)).thenApply(done -> found);
    }

    /**
     * Find the readers of a chunk. This does not need the main thread.
     *
     * @param _chunk the chunk
     * @param _world its world
     * @param _part  the blocks to look at, all in this chunk
     * @return the readers
     */
    private List<Block> readersIn(ChunkSnapshot _chunk, World _world, Area _part)
    {
        List<Block> readers = new ArrayList<>();
        for (int y = _world.getMinHeight(); y < _world.getMaxHeight(); y++)
        {
            if (_chunk.isSectionEmpty((y - _world.getMinHeight()) / SECTION))
            {
                continue;
            }
            for (int x = _part.minX(); x <= _part.maxX(); x++)
            {
                for (int z = _part.minZ(); z <= _part.maxZ(); z++)
                {
                    if (m_readers.contains(_chunk.getBlockType(x & IN_CHUNK, y, z & IN_CHUNK)))
                    {
                        readers.add(_world.getBlockAt(x, y, z));
                    }
                }
            }
        }
        return readers;
    }

    /**
     * Tell if a reader opens nothing because of the builders.
     *
     * @param _reader the reader, in the world of the builders
     * @param _map    the real map
     * @return whether it has no door, and works or does not exist on the real map
     */
    static boolean isNewWithoutDoor(Block _reader, World _map)
    {
        Block today = _map.getBlockAt(_reader.getX(), _reader.getY(), _reader.getZ());
        return IronDoor.near(_reader).isEmpty() && (today.getType() != _reader.getType() || IronDoor.near(today).isPresent());
    }

    private static Landmark door(Block _reader)
    {
        return new Landmark(LandmarkKind.DOOR, "", _reader.getX(), _reader.getY(), _reader.getZ(), blocks -> false);
    }
}
