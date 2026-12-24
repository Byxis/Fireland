package fr.byxis.fireland.world.stash;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The crosses on the ground that show the stashes. They are displays that the game never saves, so the blocks of the map
 * do not change. Call every method on the main thread.
 */
public class Marks
{
    /** The time between two checks, because a cross disappears with its chunk. */
    public static final long PERIOD_TICKS = 20;

    private static final Material EARTH = Material.MUD;
    private static final float LENGTH = 1.1f;
    private static final float WIDTH = 0.2f;
    /** The two lines have different heights, otherwise the game mixes them where they cross. */
    private static final float LOW = 0.03f;
    private static final float HIGH = 0.04f;
    private static final float TURN = (float) Math.toRadians(45);
    /** The game shows a display up to 64 blocks away when this is 1. */
    private static final float VIEW_RANGE = 0.5f;

    private final Stashes m_stashes;
    private final Map<StashPlace, List<BlockDisplay>> m_crosses = new HashMap<>();

    /**
     * Create the crosses, without showing them.
     *
     * @param _stashes the stashes
     */
    public Marks(Stashes _stashes)
    {
        this.m_stashes = _stashes;
    }

    /**
     * Show the stashes of the loaded chunks, and remove the crosses of the others.
     */
    public void refresh()
    {
        m_crosses.entrySet().removeIf(cross -> isOver(cross.getKey(), cross.getValue()));
        for (StashPlace place : m_stashes.all())
        {
            World world = Bukkit.getWorld(place.world());
            if (world != null && !m_crosses.containsKey(place) && world.isChunkLoaded(place.x() >> 4, place.z() >> 4))
            {
                m_crosses.put(place, List.of(draw(world, place, TURN, LOW), draw(world, place, -TURN, HIGH)));
            }
        }
    }

    /**
     * Remove every cross. Call it when the plugin stops.
     */
    public void clear()
    {
        m_crosses.values().forEach(cross -> cross.forEach(BlockDisplay::remove));
        m_crosses.clear();
    }

    private boolean isOver(StashPlace _place, List<BlockDisplay> _cross)
    {
        boolean isComplete = _cross.stream().allMatch(BlockDisplay::isValid);
        if (isComplete && m_stashes.contains(_place))
        {
            return false;
        }
        _cross.forEach(BlockDisplay::remove);
        return true;
    }

    private static BlockDisplay draw(World _world, StashPlace _place, float _turn, float _height)
    {
        Quaternionf turn = new Quaternionf().rotateY(_turn);
        Vector3f corner = turn.transform(new Vector3f(-LENGTH / 2, 0, -WIDTH / 2));
        return _world.spawn(_place.top(_world), BlockDisplay.class, display ->
        {
            display.setPersistent(false);
            display.setBlock(EARTH.createBlockData());
            display.setViewRange(VIEW_RANGE);
            display.setTransformation(new Transformation(corner, turn, new Vector3f(LENGTH, _height, WIDTH), new Quaternionf()));
        });
    }
}
