package fr.byxis.fireland.world.stash;

import fr.byxis.fireland.world.StashSettings;
import java.util.logging.Level;
import java.util.random.RandomGenerator;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;

/**
 * Makes a stash appear somewhere else after each one that is dug or too old. One place is tried at a time, so the server never loads
 * many chunks at once.
 */
public class StashSpawner
{
    /** The time between two tries. */
    public static final long PERIOD_TICKS = 100;

    private static final int CHUNK_SIZE = 16;

    private final Plugin m_plugin;
    private final StashSettings m_settings;
    private final Stashes m_stashes;
    private final StashGround m_ground;
    private final RandomGenerator m_random;

    /**
     * Create the task.
     *
     * @param _plugin   the plugin whose log receives the failures
     * @param _settings how many stashes there are, and where
     * @param _stashes  the stashes
     * @param _ground   checks the places
     * @param _random   draws the places
     */
    public StashSpawner(Plugin _plugin, StashSettings _settings, Stashes _stashes, StashGround _ground,
                        RandomGenerator _random)
    {
        this.m_plugin = _plugin;
        this.m_settings = _settings;
        this.m_stashes = _stashes;
        this.m_ground = _ground;
        this.m_random = _random;
    }

    /**
     * Forget the stashes that nobody found, then try one place in each world where one is missing.
     */
    public void run()
    {
        m_stashes.removeOlderThan(m_settings.lifetime());
        m_settings.areas().forEach((name, area) ->
        {
            World world = Bukkit.getWorld(name);
            if (world != null && isMissingIn(world))
            {
                tryIn(world, draw(area), draw(area));
            }
        });
    }

    private int draw(StashArea _area)
    {
        return m_random.nextInt(-_area.radius(), _area.radius());
    }

    private void tryIn(World _world, int _x, int _z)
    {
        int x = insideChunk(_x);
        int z = insideChunk(_z);
        _world.getChunkAtAsync(Math.floorDiv(x, CHUNK_SIZE), Math.floorDiv(z, CHUNK_SIZE), false)
                .thenAccept(chunk ->
                {
                    if (chunk != null)
                    {
                        tryAt(_world, x, z);
                    }
                })
                .exceptionally(error ->
                {
                    m_plugin.getLogger().log(Level.SEVERE, "Could not look for the place of a stash", error);
                    return null;
                });
    }

    /**
     * Move a position away from the borders of its chunk, so the blocks around it are in the same chunk.
     *
     * @param _position a position on one axis
     * @return the nearest position whose surroundings are in the chunk
     */
    static int insideChunk(int _position)
    {
        int start = Math.floorDiv(_position, CHUNK_SIZE) * CHUNK_SIZE;
        return Math.clamp(_position, start + StashGround.MARGIN, start + CHUNK_SIZE - 1 - StashGround.MARGIN);
    }

    /**
     * Put a stash in a loaded chunk, if the place is right.
     *
     * @param _world the world
     * @param _x     the position from west to east
     * @param _z     the position from north to south
     */
    void tryAt(World _world, int _x, int _z)
    {
        if (isMissingIn(_world) && isFarFromEverything(_world, _x, _z))
        {
            m_ground.at(_world, _x, _z).ifPresent(m_stashes::add);
        }
    }

    private boolean isMissingIn(World _world)
    {
        return m_stashes.countIn(_world.getName()) < m_settings.areas().get(_world.getName()).count();
    }

    private boolean isFarFromEverything(World _world, int _x, int _z)
    {
        boolean isNearPlayer = _world.getPlayers().stream()
                .anyMatch(player -> Math.hypot(player.getX() - _x, player.getZ() - _z) < m_settings.playerDistance());
        return !isNearPlayer && m_stashes.all().stream()
                .filter(place -> place.world().equals(_world.getName()))
                .noneMatch(place -> place.distanceTo(_x, _z) < m_settings.distance());
    }
}
