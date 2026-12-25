package fr.byxis.fireland.hub.map;

import com.sk89q.worldedit.extent.clipboard.Clipboard;
import fr.byxis.fireland.hub.landmark.Blocks;
import fr.byxis.fireland.hub.landmark.Landmark;
import fr.byxis.fireland.hub.landmark.LootLink;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.ChunkSnapshot;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;

/**
 * Reads and writes the zones in the world of the builders while people play, one small part in each tick. Call every method on
 * the main thread. The answers also come back there.
 */
public class ZoneWorker implements ZoneWork
{
    /** How far around a zone a forgotten block is looked for. */
    private static final int MARGIN = 16;
    /** How many chunks are compared at the same time. */
    private static final int LANES = 8;
    /** The time that the search of the problems can take in each tick. */
    private static final Duration READING = Duration.ofMillis(5);

    private final String m_build;
    private final String m_map;
    private final ZoneFiles m_files;
    private final WorldCopy m_copy;
    private final WorldCopy m_reading;
    private final ZoneCheck m_check;
    private final LootCopy m_loot;
    private final Executor m_mainThread;
    private final Executor m_background;

    /**
     * Create the worker.
     *
     * @param _plugin the plugin that asks for the work
     * @param _build  the name of the world of the builders
     * @param _map    the name of the world of the real map
     * @param _files  where an approved zone is written
     * @param _check  finds what an update would break
     * @param _loot   copies the links of the chests
     */
    ZoneWorker(Plugin _plugin, String _build, String _map, ZoneFiles _files, ZoneCheck _check, LootCopy _loot)
    {
        this.m_build = _build;
        this.m_map = _map;
        this.m_files = _files;
        this.m_mainThread = nextTick(_plugin);
        this.m_copy = new WorldCopy(_plugin, Duration.ZERO);
        this.m_reading = new WorldCopy(_plugin, READING);
        this.m_check = _check;
        this.m_loot = _loot;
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

    @Override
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

    @Override
    public CompletableFuture<List<Landmark>> findProblems(Area _zone)
    {
        return findProblems(_zone, Blocks.of(findWorld(m_build)));
    }

    private CompletableFuture<List<Landmark>> findProblems(Area _zone, Blocks _next)
    {
        World map = findWorld(m_map);
        return m_check.find(m_reading, map, _zone, _next)
                .thenCombine(m_check.findDoors(findWorld(m_build), map, _zone, m_mainThread, m_background),
                        (landmarks, doors) -> Stream.concat(landmarks.stream(), doors.stream()).toList());
    }

    @Override
    public CompletableFuture<List<Landmark>> freeze(MapZone _zone, boolean _isConfirmed)
    {
        World build = findWorld(m_build);
        return m_copy.read(build, _zone.area(), true).thenCompose(content -> findProblems(_zone.area(), WorldCopy.blocksOf(content))
                .thenCompose(problems ->
                {
                    List<Landmark> refused = problems.stream()
                            .filter(problem -> !_isConfirmed || !problem.kind().canDisappear()).toList();
                    if (!refused.isEmpty())
                    {
                        return CompletableFuture.completedFuture(refused);
                    }
                    Set<LootLink> loot = m_loot.in(build, _zone.area());
                    return CompletableFuture.runAsync(() -> m_files.approve(_zone.name(), loot,
                            file -> Schematics.write(content, file)), m_background).thenApplyAsync(done -> refused, m_mainThread);
                }));
    }

    @Override
    public CompletableFuture<Void> refresh(MapZone _zone)
    {
        World build = findWorld(m_build);
        World map = findWorld(m_map);
        return m_copy.read(map, _zone.area(), false).thenCompose(content -> m_copy.write(build, content, block -> false))
                .thenRun(() -> m_loot.write(build, _zone.area(), m_loot.in(map, _zone.area()), true));
    }

    @Override
    public CompletableFuture<Area> measure(Path _schematic)
    {
        World build = findWorld(m_build);
        return read(_schematic).thenApply(content -> WorldCopy.areaOf(build, content));
    }

    private CompletableFuture<Clipboard> read(Path _schematic)
    {
        return CompletableFuture.supplyAsync(() -> Schematics.read(_schematic), m_background)
                .thenApplyAsync(Function.identity(), m_mainThread);
    }

    @Override
    public CompletableFuture<Void> paste(Path _schematic)
    {
        World build = findWorld(m_build);
        return read(_schematic).thenCompose(content -> m_copy.write(build, content, block -> false));
    }
}
