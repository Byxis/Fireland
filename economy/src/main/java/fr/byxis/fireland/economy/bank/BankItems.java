package fr.byxis.fireland.economy.bank;

import fr.byxis.fireland.economy.task.Background;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.inventory.ItemStack;

/**
 * The items of the banks. A chest that closes is saved with the world. Until the database confirms it, the chest stays in
 * memory, so an item is never lost nor copied when the bank opens again too soon. Call every method on the main thread.
 */
public class BankItems
{
    private final BankItemRepository m_repository;
    private final Background m_background;
    private final Logger m_logger;
    private final Map<ChestKey, Map<Integer, byte[]>> m_unsaved = new ConcurrentHashMap<>();

    /**
     * Create the service.
     *
     * @param _repository reads and writes the items
     * @param _background runs what uses the database
     * @param _logger     where the failures are written
     */
    public BankItems(BankItemRepository _repository, Background _background, Logger _logger)
    {
        this.m_repository = _repository;
        this.m_background = _background;
        this.m_logger = _logger;
    }

    /**
     * Read every item of a bank.
     *
     * @param _owner     the player, connected or not
     * @param _answer    receives the items by slot, counted from the first chest
     * @param _onFailure runs if one item cannot be read, because saving the others would delete it
     */
    public void load(UUID _owner, Consumer<Map<Integer, ItemStack>> _answer, Runnable _onFailure)
    {
        m_background.run(() -> m_repository.load(_owner), stored ->
        {
            Map<Integer, ItemStack> items;
            try
            {
                items = read(withUnsaved(_owner, stored));
            }
            catch (RuntimeException e)
            {
                m_logger.log(Level.SEVERE, "The bank of " + _owner + " contains an unreadable item", e);
                _onFailure.run();
                return;
            }
            _answer.accept(items);
        }, _onFailure);
    }

    /**
     * Replace the items of one chest. They are written by the next save.
     *
     * @param _owner the player
     * @param _chest the number of the chest, from 0
     * @param _items the items by slot, counted from the first chest
     */
    public void save(UUID _owner, int _chest, Map<Integer, ItemStack> _items)
    {
        Map<Integer, byte[]> written = new TreeMap<>();
        _items.forEach((slot, item) -> written.put(slot, item.serializeAsBytes()));
        m_unsaved.put(new ChestKey(_owner, _chest), written);
    }

    /**
     * Save every chest that changed. The work is done off the main thread.
     */
    public void saveAll()
    {
        Map.copyOf(m_unsaved).forEach(this::write);
    }

    /**
     * Save the chests of one player. The work is done off the main thread.
     *
     * @param _uuid the player
     */
    public void save(UUID _uuid)
    {
        m_unsaved.forEach((chest, items) ->
        {
            if (chest.owner().equals(_uuid))
            {
                write(chest, items);
            }
        });
    }

    /**
     * Count the chests that are not in the database yet.
     *
     * @return the number of chests
     */
    public int countUnsaved()
    {
        return m_unsaved.size();
    }

    private void write(ChestKey _key, Map<Integer, byte[]> _items)
    {
        m_background.run(() -> m_repository.save(_key.owner(), _key.chest(), _items),
                () -> m_unsaved.remove(_key, _items),
                () -> m_logger.log(Level.SEVERE, "The chest {0} of the bank of {1} is not saved yet",
                        new Object[] {_key.chest(), _key.owner()}));
    }

    private Map<Integer, byte[]> withUnsaved(UUID _owner, Map<Integer, byte[]> _stored)
    {
        Map<Integer, byte[]> items = new TreeMap<>(_stored);
        m_unsaved.forEach((key, unsaved) ->
        {
            if (key.owner().equals(_owner))
            {
                items.keySet().removeIf(slot -> slot / BankChest.SIZE == key.chest());
                items.putAll(unsaved);
            }
        });
        return items;
    }

    private static Map<Integer, ItemStack> read(Map<Integer, byte[]> _items)
    {
        Map<Integer, ItemStack> items = new TreeMap<>();
        _items.forEach((slot, item) -> items.put(slot, ItemStack.deserializeBytes(item)));
        return items;
    }

    /**
     * One chest of one player.
     */
    private record ChestKey(UUID owner, int chest)
    {
    }
}
