package fr.byxis.fireland.hub.map;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import org.bukkit.Bukkit;
import org.bukkit.ChunkSnapshot;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;

/**
 * Reads and writes the zones in the world of the builders while people play, one small part in each tick. Call every method on
 * the main thread. The answers also come back there.
 */
public class ZoneWorker
{
    /** How far around a zone a forgotten block is looked for. */
    private static final int MARGIN = 16;
    /** How many chunks are compared at the same time. */
    private static final int LANES = 8;

    private final String m_build;
    private final String m_map;
    private final ZoneFiles m_files;
    private final WorldCopy m_copy;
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
        this.m_build = _build;
        this.m_map = _map;
        this.m_files = _files;
        this.m_mainThread = nextTick(_plugin);
        this.m_copy = new WorldCopy(_plugin, Duration.ZERO);
        this.m_background = background(_plugin);
    }

    /**
     * Run tasks on the main thread. Without a delay of one tick, a task that asks for another one would run it in the same tick.
     *
     * @param _plugin the plugin that owns the tasks
     * @return the executor
     */
    static Executor nextTick(Plugin _plugin)
    {
        return task -> Bukkit.getScheduler().runTaskLater(_plugin, task, 1);
    }

    /**
     * Run tasks beside the game.
     *
     * @param _plugin the plugin that owns the tasks
     * @return the executor
     */
    static Executor background(Plugin _plugin)
    {
        return task -> Bukkit.getScheduler().runTaskAsynchronously(_plugin, task);
    }

    /**
     * Find a world that must exist.
     *
     * @param _name its name
     * @return the world
     * @throws IllegalStateException if it is not loaded
     */
    static World findWorld(String _name)
    {
        World world = Bukkit.getWorld(_name);
        if (world == null)
        {
            throw new IllegalStateException("The world " + _name + " is not loaded");
        }
        return world;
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
        return WorldCopy.forEach(_zone.grow(MARGIN).cutByChunk(), LANES, part -> snapshot(build, part)
                .thenCombine(snapshot(map, part), (built, real) -> new ChunkSnapshot[] {built, real})
                .thenApplyAsync(chunks -> ZoneDifference.between(chunks[0], chunks[1], map.getMinHeight(), map.getMaxHeight(),
                        part, _zone), m_background)
                .thenAcceptAsync(found -> total.accumulateAndGet(found, ZoneDifference::plus), m_mainThread))
                .thenApply(done -> total.get());
    }

    private static CompletableFuture<ChunkSnapshot> snapshot(World _world, Area _part)
    {
        return WorldCopy.load(_world, _part).thenApply(chunk -> chunk.getChunkSnapshot(false, false, false));
    }

    /**
     * Freeze a zone in its file, with its biomes and its decoration.
     *
     * @param _zone the zone
     * @return done once the file is complete
     */
    public CompletableFuture<Void> freeze(MapZone _zone)
    {
        return m_copy.read(findWorld(m_build), _zone.area(), true)
                .thenAcceptAsync(content -> m_files.approve(_zone.name(), file -> Schematics.write(content, file)), m_background)
                .thenApplyAsync(Function.identity(), m_mainThread);
    }

    /**
     * Copy the real map into a zone. The work of the builders there is lost.
     *
     * @param _zone the zone
     * @return done once the zone is the same as the real map
     */
    public CompletableFuture<Void> refresh(MapZone _zone)
    {
        World build = findWorld(m_build);
        return m_copy.read(findWorld(m_map), _zone.area(), false).thenCompose(content -> m_copy.write(build, content));
    }
}
