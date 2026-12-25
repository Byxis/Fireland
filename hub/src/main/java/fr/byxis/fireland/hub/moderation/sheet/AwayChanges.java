package fr.byxis.fireland.hub.moderation.sheet;

import fr.byxis.fireland.common.task.Background;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * What the staff changed in the inventory of the players who are not connected. A change waits for its player, in memory and
 * saved with the world, at the same moment as the inventory of the moderator. Call every method on the main thread.
 */
public class AwayChanges
{
    private final AwayChangeRepository m_repository;
    private final Background m_background;
    private final Logger m_logger;
    private final Map<UUID, Map<Integer, AwayChange>> m_changes = new HashMap<>();
    private final List<StoredChange> m_unreadable = new ArrayList<>();
    private List<AwayChange> m_saved = List.of();

    /**
     * Create the list, which is empty until it is loaded.
     *
     * @param _repository reads and writes the changes
     * @param _background runs what uses the database
     * @param _logger     reports a change that cannot be applied or saved
     */
    public AwayChanges(AwayChangeRepository _repository, Background _background, Logger _logger)
    {
        this.m_repository = _repository;
        this.m_background = _background;
        this.m_logger = _logger;
    }

    /**
     * Read the changes. It blocks, so call it when the server starts. A change that cannot be read stays in the database.
     */
    public void load()
    {
        for (StoredChange stored : m_repository.load())
        {
            try
            {
                put(stored.read());
            }
            catch (RuntimeException e)
            {
                m_logger.log(Level.SEVERE, e, () -> "The change of the slot " + stored.slot() + " of " + stored.player()
                        + " cannot be read, so it waits");
                m_unreadable.add(stored);
            }
        }
        m_saved = all();
    }

    /**
     * Tell if the item of a slot is known. While an older change of this slot cannot be read, nobody knows if the staff has already
     * taken the item, so the slot must not change again.
     *
     * @param _player the player
     * @param _slot   the slot
     * @return false if a change that cannot be read waits for this slot
     */
    boolean isReadable(UUID _player, int _slot)
    {
        return m_unreadable.stream().noneMatch(change -> change.player().equals(_player) && change.slot() == _slot);
    }

    /**
     * Read a slot of a player who is not connected.
     *
     * @param _player the player
     * @param _slot   the slot
     * @param _saved  the item in their file
     * @return a copy of the item that they will find
     */
    ItemStack read(UUID _player, int _slot, ItemStack _saved)
    {
        AwayChange change = m_changes.getOrDefault(_player, Map.of()).get(_slot);
        return (change != null && isSame(change.before(), _saved) ? change.after() : _saved).clone();
    }

    /**
     * Change a slot of a player who is not connected.
     *
     * @param _player the player
     * @param _slot   the slot
     * @param _saved  the item in their file
     * @param _item   the item that they will find
     */
    void write(UUID _player, int _slot, ItemStack _saved, ItemStack _item)
    {
        if (isSame(_saved, _item))
        {
            m_changes.getOrDefault(_player, new HashMap<>()).remove(_slot);
        }
        else
        {
            put(new AwayChange(_player, _slot, _saved.clone(), _item.clone()));
        }
    }

    /**
     * Give to a player the changes that waited for them.
     *
     * @param _player the player who connects
     */
    public void apply(Player _player)
    {
        Map<Integer, AwayChange> changes = m_changes.remove(_player.getUniqueId());
        if (changes == null)
        {
            return;
        }
        Belongings items = new CarriedItems(_player);
        for (AwayChange change : changes.values())
        {
            if (isSame(items.at(change.slot()), change.before()))
            {
                items.set(change.slot(), change.after());
            }
            else
            {
                m_logger.log(Level.WARNING, "{0} has {1} in the slot {2} instead of {3}, so it does not become {4}",
                        new Object[] {_player.getName(), items.at(change.slot()), change.slot(), change.before(),
                                change.after()});
            }
        }
    }

    /**
     * Save what changed. The work is done off the main thread.
     */
    public void save()
    {
        List<AwayChange> changes = all();
        if (!changes.equals(m_saved))
        {
            List<StoredChange> stored = Stream.concat(changes.stream().map(StoredChange::of), m_unreadable.stream()).toList();
            m_background.run(() -> m_repository.save(stored), () -> m_saved = changes, () -> m_logger.log(Level.SEVERE,
                    "{0} changes for players who are not connected are not saved yet", changes.size()));
        }
    }

    private void put(AwayChange _change)
    {
        m_changes.computeIfAbsent(_change.player(), player -> new HashMap<>()).put(_change.slot(), _change);
    }

    private List<AwayChange> all()
    {
        return m_changes.values().stream().flatMap(changes -> changes.values().stream()).toList();
    }

    private static boolean isSame(ItemStack _first, ItemStack _second)
    {
        return _first.isEmpty() && _second.isEmpty() || _first.equals(_second);
    }
}
