package fr.byxis.fireland.world.stash;

import java.util.HashMap;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * The crosses on the ground that show the stashes, drawn by the resource pack. They are displays that the game never saves,
 * so the blocks of the map do not change. Call every method on the main thread.
 */
public class Marks
{
    /** The time between two checks, because a cross disappears with its chunk. */
    public static final long PERIOD_TICKS = 20;

    /** The item that the resource pack draws as a cross. A player without the pack sees this block, flat, instead. */
    private static final Material ITEM = Material.ROOTED_DIRT;
    private static final int MODEL = 1;
    /** The item is flattened from a block to a pixel, so the block that a player without the pack sees is flat too. */
    private static final float THICKNESS = 1 / 16f;
    /** An item is drawn around its center, so it goes up by half of its thickness, and a little more to stay out of the ground. */
    private static final float HEIGHT = THICKNESS / 2 + 0.005f;
    /** The game shows a display up to 64 blocks away when this is 1. */
    private static final float VIEW_RANGE = 0.5f;

    private final Stashes m_stashes;
    private final Map<StashPlace, ItemDisplay> m_crosses = new HashMap<>();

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
                m_crosses.put(place, draw(world, place));
            }
        }
    }

    /**
     * Remove every cross. Call it when the plugin stops.
     */
    public void clear()
    {
        m_crosses.values().forEach(ItemDisplay::remove);
        m_crosses.clear();
    }

    private boolean isOver(StashPlace _place, ItemDisplay _cross)
    {
        if (_cross.isValid() && m_stashes.contains(_place))
        {
            return false;
        }
        _cross.remove();
        return true;
    }

    private static ItemDisplay draw(World _world, StashPlace _place)
    {
        ItemStack item = new ItemStack(ITEM);
        item.editMeta(meta -> meta.setCustomModelData(MODEL));
        return _world.spawn(_place.top(_world), ItemDisplay.class, display ->
        {
            display.setPersistent(false);
            display.setItemStack(item);
            display.setViewRange(VIEW_RANGE);
            display.setTransformation(new Transformation(new Vector3f(0, HEIGHT, 0), new AxisAngle4f(),
                    new Vector3f(1, THICKNESS, 1), new AxisAngle4f()));
        });
    }
}
