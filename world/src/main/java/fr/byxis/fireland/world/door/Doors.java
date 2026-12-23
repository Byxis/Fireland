package fr.byxis.fireland.world.door;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Opens the iron doors for some seconds. The open ones are also written in their chunk, which is saved with its blocks:
 * after a crash, a door that was saved open is closed when its chunk loads. Call every method on the main thread.
 */
public class Doors
{
    static final long OPENING_TICKS = 50;
    static final int TICKS_PER_SECOND = 20;

    private static final String ACCEPTED = "minecraft:gun.hud.passcard";
    private static final float ACCEPTED_VOLUME = 0.1f;

    private static final int COORDINATES = 3;

    private final Plugin m_plugin;
    private final NamespacedKey m_openDoors;
    private final Set<Block> m_opening = new HashSet<>();
    private final Map<Block, Integer> m_closingTicks = new HashMap<>();

    /**
     * Create the service, without any open door.
     *
     * @param _plugin the plugin that owns the tasks
     */
    public Doors(Plugin _plugin)
    {
        this.m_plugin = _plugin;
        this.m_openDoors = new NamespacedKey(_plugin, "open_doors");
    }

    /**
     * Open a door after a moment, then close it. If it is already open, it closes after the last opening. Nothing happens
     * if it is about to open.
     *
     * @param _door    the door
     * @param _seconds how long it stays open
     * @param _reader  the reader, which plays a sound
     */
    public void open(IronDoor _door, int _seconds, Block _reader)
    {
        if (_door.leaves().stream().anyMatch(m_opening::contains))
        {
            return;
        }
        m_opening.addAll(_door.leaves());
        _reader.getWorld().playSound(_reader.getLocation(), ACCEPTED, SoundCategory.PLAYERS, ACCEPTED_VOLUME, 1);
        later(OPENING_TICKS, () -> openNow(_door, _seconds * TICKS_PER_SECOND));
    }

    /**
     * Close every open door. Call it when the plugin stops, because nothing would close them later.
     */
    public void closeAll()
    {
        List.copyOf(m_closingTicks.keySet()).forEach(this::close);
    }

    /**
     * Close the doors of a chunk that a crash left open. Call it when the chunk is loaded.
     *
     * @param _chunk the chunk
     */
    public void closeForgotten(Chunk _chunk)
    {
        int[] places = _chunk.getPersistentDataContainer().get(m_openDoors, PersistentDataType.INTEGER_ARRAY);
        if (places == null)
        {
            return;
        }
        for (int i = 0; i < places.length; i += COORDINATES)
        {
            Block leaf = _chunk.getWorld().getBlockAt(places[i], places[i + 1], places[i + 2]);
            if (!m_closingTicks.containsKey(leaf))
            {
                IronDoor.move(leaf, false);
            }
        }
        remember(_chunk);
    }

    private void close(Block _leaf)
    {
        m_closingTicks.remove(_leaf);
        IronDoor.move(_leaf, false);
        remember(_leaf.getChunk());
    }

    private void remember(Chunk _chunk)
    {
        int[] places = m_closingTicks.keySet().stream()
                .filter(leaf -> leaf.getChunk().equals(_chunk))
                .flatMapToInt(leaf -> IntStream.of(leaf.getX(), leaf.getY(), leaf.getZ()))
                .toArray();
        if (places.length == 0)
        {
            _chunk.getPersistentDataContainer().remove(m_openDoors);
        }
        else
        {
            _chunk.getPersistentDataContainer().set(m_openDoors, PersistentDataType.INTEGER_ARRAY, places);
        }
    }

    private void openNow(IronDoor _door, int _ticks)
    {
        m_opening.removeAll(_door.leaves());
        for (Block leaf : _door.leaves())
        {
            IronDoor.move(leaf, true);
            m_closingTicks.merge(leaf, now() + _ticks, Math::max);
            remember(leaf.getChunk());
        }
        play(_door.leaves().iterator().next(), Sound.BLOCK_IRON_DOOR_OPEN);
        later(_ticks, () -> closeFinished(_door));
    }

    private void closeFinished(IronDoor _door)
    {
        List<Block> finished = _door.leaves().stream()
                .filter(leaf -> m_closingTicks.getOrDefault(leaf, Integer.MAX_VALUE) <= now())
                .toList();
        finished.forEach(this::close);
        finished.stream().findFirst().ifPresent(leaf -> play(leaf, Sound.BLOCK_IRON_DOOR_CLOSE));
    }

    private int now()
    {
        return m_plugin.getServer().getCurrentTick();
    }

    private void later(long _ticks, Runnable _task)
    {
        m_plugin.getServer().getScheduler().runTaskLater(m_plugin, _task, _ticks);
    }

    private static void play(Block _door, Sound _sound)
    {
        _door.getWorld().playSound(_door.getLocation().toCenterLocation(), _sound, SoundCategory.BLOCKS, 1, 1);
    }
}
