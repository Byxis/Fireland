package fr.byxis.fireland.hub.map;

import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.entity.BaseEntity;
import com.sk89q.worldedit.extent.clipboard.BlockArrayClipboard;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardWriter;
import com.sk89q.worldedit.function.operation.ForwardExtentCopy;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Hanging;
import org.bukkit.plugin.Plugin;

/**
 * Reads the zones in the world of the builders, chunk by chunk, so the players do not feel it. Call every method on the main
 * thread. The answers also come back there.
 */
public class ZoneWorker
{
    /** How far around a zone a forgotten block is looked for. */
    private static final int MARGIN = 16;
    /** How many chunks are compared at the same time. */
    private static final int LANES = 8;
    /** How many blocks of the height of a chunk are copied in one tick. A whole chunk is longer than a tick. */
    private static final int SLICE = 128;

    private final Plugin m_plugin;
    private final String m_build;
    private final String m_map;
    private final ZoneFiles m_files;
    /** Runs a task at the next tick. Without any delay, a task that asks for another one would run it in the same tick. */
    private final Executor m_mainThread;
    private final Executor m_background;

    /**
     * Create the worker.
     *
     * @param _plugin the plugin that asks for the work
     * @param _build  the name of the world of the builders
     * @param _map    the name of the world of the real map
     * @param _files  where an approved zone is written
     */
    public ZoneWorker(Plugin _plugin, String _build, String _map, ZoneFiles _files)
    {
        this.m_plugin = _plugin;
        this.m_build = _build;
        this.m_map = _map;
        this.m_files = _files;
        this.m_mainThread = task -> Bukkit.getScheduler().runTaskLater(_plugin, task, 1);
        this.m_background = task -> Bukkit.getScheduler().runTaskAsynchronously(_plugin, task);
    }

    /**
     * Compare a zone, and what is around it, with the real map.
     *
     * @param _zone the limits of the zone
     * @return the difference, later
     */
    public CompletableFuture<ZoneDifference> compare(Area _zone)
    {
        World build = findWorld(m_build);
        World map = findWorld(m_map);
        AtomicReference<ZoneDifference> total = new AtomicReference<>(ZoneDifference.NONE);
        return forEach(_zone.grow(MARGIN).cutByChunk(), LANES, part -> snapshot(build, part)
                .thenCombine(snapshot(map, part), (built, real) -> new ChunkSnapshot[] {built, real})
                .thenApplyAsync(chunks -> ZoneDifference.between(chunks[0], chunks[1], map.getMinHeight(), map.getMaxHeight(),
                        part, _zone), m_background)
                .thenAcceptAsync(found -> total.accumulateAndGet(found, ZoneDifference::plus), m_mainThread))
                .thenApply(done -> total.get());
    }

    private static World findWorld(String _name)
    {
        World world = Bukkit.getWorld(_name);
        if (world == null)
        {
            throw new IllegalStateException("The world " + _name + " is not loaded");
        }
        return world;
    }

    private static CompletableFuture<ChunkSnapshot> snapshot(World _world, Area _part)
    {
        return load(_world, _part).thenApply(chunk -> chunk.getChunkSnapshot(false, false, false));
    }

    private static CompletableFuture<Chunk> load(World _world, Area _part)
    {
        return _world.getChunkAtAsync(Area.chunkOf(_part.minX()), Area.chunkOf(_part.minZ()));
    }

    private static <T> CompletableFuture<Void> forEach(List<T> _parts, int _lanes, Function<T, CompletableFuture<Void>> _step)
    {
        CompletableFuture<?>[] lanes = new CompletableFuture<?>[_lanes];
        for (int lane = 0; lane < _lanes; lane++)
        {
            CompletableFuture<Void> steps = CompletableFuture.completedFuture(null);
            for (int index = lane; index < _parts.size(); index += _lanes)
            {
                T part = _parts.get(index);
                steps = steps.thenCompose(done -> _step.apply(part));
            }
            lanes[lane] = steps;
        }
        return CompletableFuture.allOf(lanes);
    }

    /**
     * Freeze a zone in its file, with its biomes and its decoration. One slice of a chunk is copied at each tick.
     *
     * @param _zone the zone
     * @return done once the file is complete
     */
    public CompletableFuture<Void> freeze(MapZone _zone)
    {
        World build = findWorld(m_build);
        Area area = _zone.area();
        CuboidRegion region = regionOf(build, area, build.getMinHeight(), build.getMaxHeight());
        Clipboard clipboard = new BlockArrayClipboard(region);
        clipboard.setOrigin(region.getMinimumPoint());
        List<Slice> slices = area.cutByChunk().stream().flatMap(part -> cut(build, part)).toList();
        return forEach(slices, 1, slice -> load(build, slice.part())
                .thenAcceptAsync(chunk -> copy(chunk, slice, clipboard), m_mainThread))
                .thenRunAsync(() -> m_files.approve(_zone.name(), file -> write(clipboard, file)), m_background)
                .thenApplyAsync(Function.identity(), m_mainThread);
    }

    private static Stream<Slice> cut(World _world, Area _part)
    {
        return IntStream.iterate(_world.getMinHeight(), bottom -> bottom < _world.getMaxHeight(), bottom -> bottom + SLICE)
                .mapToObj(bottom -> new Slice(_part, bottom, Math.min(bottom + SLICE, _world.getMaxHeight())));
    }

    private static CuboidRegion regionOf(World _world, Area _area, int _bottom, int _top)
    {
        return new CuboidRegion(BukkitAdapter.adapt(_world), BlockVector3.at(_area.minX(), _bottom, _area.minZ()),
                BlockVector3.at(_area.maxX(), _top - 1, _area.maxZ()));
    }

    private void copy(Chunk _chunk, Slice _slice, Clipboard _clipboard)
    {
        CuboidRegion region = regionOf(_chunk.getWorld(), _slice.part(), _slice.bottom(), _slice.top());
        ForwardExtentCopy copy = new ForwardExtentCopy(region.getWorld(), region, _clipboard, region.getMinimumPoint());
        copy.setCopyingBiomes(true);
        copy.setCopyingEntities(false);
        try
        {
            Operations.complete(copy);
        }
        catch (WorldEditException e)
        {
            throw new CompletionException(e);
        }
        for (Entity entity : _chunk.getEntities())
        {
            if (isDecoration(entity) && _slice.contains(entity.getLocation()))
            {
                BaseEntity state = BukkitAdapter.adapt(entity).getState();
                if (state != null)
                {
                    _clipboard.createEntity(BukkitAdapter.adapt(entity.getLocation()), state);
                }
            }
        }
    }

    /**
     * Tell if an entity belongs to the decor. What the plugin created, such as a note, stays in its world.
     *
     * @param _entity the entity
     * @return whether an update copies it
     */
    boolean isDecoration(Entity _entity)
    {
        boolean isDecor = _entity instanceof Hanging || _entity instanceof ArmorStand || _entity instanceof Display;
        return isDecor && _entity.getPersistentDataContainer().getKeys().stream()
                .noneMatch(key -> key.getNamespace().equals(m_plugin.namespace()));
    }

    private static void write(Clipboard _clipboard, Path _file) throws IOException
    {
        ClipboardFormat format = ClipboardFormats.findByAlias("schem");
        if (format == null)
        {
            throw new IOException("WorldEdit does not know the format of the schematics");
        }
        try (ClipboardWriter writer = format.getWriter(Files.newOutputStream(_file)))
        {
            writer.write(_clipboard);
        }
    }

    private record Slice(Area part, int bottom, int top)
    {
        private boolean contains(Location _place)
        {
            return part.contains(_place.getBlockX(), _place.getBlockZ()) && _place.getBlockY() >= bottom && _place.getBlockY() < top;
        }
    }
}
