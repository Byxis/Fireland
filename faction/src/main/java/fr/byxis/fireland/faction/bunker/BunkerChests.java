package fr.byxis.fireland.faction.bunker;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.entity.HumanEntity;

/**
 * The chests of every bunker. The stored items are read once, at the first time that a chest is opened. Call it on the main
 * thread.
 */
public class BunkerChests
{
    private final Logger m_logger;
    private final Map<ChestId, Map<Integer, byte[]>> m_stored = new HashMap<>();
    private final Map<ChestId, BunkerChest> m_opened = new HashMap<>();
    private final Unsaved<ChestId, Map<Integer, byte[]>> m_unsaved = new Unsaved<>();

    /**
     * Create the chests, which are empty until they are loaded.
     *
     * @param _logger where the unreadable chests are written
     */
    public BunkerChests(Logger _logger)
    {
        this.m_logger = _logger;
    }

    /**
     * Receive the stored items.
     *
     * @param _chests the items of the chests that are not empty, by slot
     */
    void load(Map<ChestId, Map<Integer, byte[]>> _chests)
    {
        m_stored.putAll(_chests);
    }

    /**
     * Open a chest for a player. The caller checks who opens it.
     *
     * @param _player the player
     * @param _id     the chest
     * @return false if an item cannot be read. The stored items are then kept as they are
     */
    boolean open(HumanEntity _player, ChestId _id)
    {
        Optional<BunkerChest> chest = find(_id);
        chest.ifPresent(found ->
        {
            found.touch();
            _player.openInventory(found.getInventory());
        });
        return chest.isPresent();
    }

    /**
     * Remove every chest of a faction, with its items.
     *
     * @param _faction the number of the faction
     */
    void remove(int _faction)
    {
        List.copyOf(m_opened.keySet()).stream().filter(id -> id.faction() == _faction).forEach(id ->
        {
            close(m_opened.remove(id));
            m_unsaved.remove(id);
        });
        List.copyOf(m_stored.keySet()).stream().filter(id -> id.faction() == _faction).forEach(id ->
        {
            m_stored.remove(id);
            m_unsaved.remove(id);
        });
    }

    /**
     * Close every chest, before the server stops.
     */
    void closeAll()
    {
        m_opened.values().forEach(BunkerChests::close);
    }

    /**
     * Write down the items of the chests that were opened since the last call.
     */
    void collect()
    {
        m_opened.forEach((id, chest) ->
        {
            if (chest.takeTouched())
            {
                m_unsaved.put(id, chest.contents());
            }
        });
    }

    /**
     * Get what must be saved.
     *
     * @return the changes, up to the last {@link #collect()}
     */
    Unsaved<ChestId, Map<Integer, byte[]>> unsaved()
    {
        return m_unsaved;
    }

    private Optional<BunkerChest> find(ChestId _id)
    {
        if (!m_opened.containsKey(_id))
        {
            try
            {
                m_opened.put(_id, new BunkerChest(_id.number(), m_stored.getOrDefault(_id, Map.of())));
                m_stored.remove(_id);
            }
            catch (RuntimeException e)
            {
                m_logger.log(Level.SEVERE, "The items of the " + _id + " cannot be read, so it stays closed", e);
            }
        }
        return Optional.ofNullable(m_opened.get(_id));
    }

    private static void close(BunkerChest _chest)
    {
        List.copyOf(_chest.getInventory().getViewers()).forEach(HumanEntity::closeInventory);
    }
}
