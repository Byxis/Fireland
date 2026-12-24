package fr.byxis.fireland.faction.bunker;

import fr.byxis.fireland.common.task.Background;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Reads and saves the bunkers, their chests and their visitors together. A save always takes everything that changed, never
 * the part of one player, because the items of a chest come from several inventories.
 */
public class BunkerSaver
{
    private final BunkerRepository m_repository;
    private final Bunkers m_bunkers;
    private final BunkerChests m_chests;
    private final Visits m_visits;
    private final Background m_background;
    private final Logger m_logger;

    /**
     * Create the saver.
     *
     * @param _repository reads and writes
     * @param _bunkers    the bunkers
     * @param _chests     their chests
     * @param _visits     their visitors
     * @param _background runs what uses the database
     * @param _logger     where the failures are written
     */
    public BunkerSaver(BunkerRepository _repository, Bunkers _bunkers, BunkerChests _chests, Visits _visits,
            Background _background, Logger _logger)
    {
        this.m_repository = _repository;
        this.m_bunkers = _bunkers;
        this.m_chests = _chests;
        this.m_visits = _visits;
        this.m_background = _background;
        this.m_logger = _logger;
    }

    /**
     * Read everything. It blocks, so call it when the server starts.
     */
    public void load()
    {
        StoredBunkers stored = m_repository.load();
        m_bunkers.load(stored.bunkers());
        m_chests.load(stored.chests());
        m_visits.load(stored.returns());
    }

    /**
     * Save everything that changed. The work is done off the main thread.
     */
    public void saveAll()
    {
        m_chests.collect();
        BunkerChanges changes = new BunkerChanges(m_bunkers.unsaved().changes(), m_chests.unsaved().changes(),
                m_visits.unsaved().changes());
        if (!changes.isEmpty())
        {
            m_background.run(() -> m_repository.save(changes), () -> markSaved(changes),
                    () -> m_logger.log(Level.SEVERE, "The last changes of the bunkers are not saved yet"));
        }
    }

    private void markSaved(BunkerChanges _changes)
    {
        m_bunkers.unsaved().markSaved(_changes.bunkers());
        m_chests.unsaved().markSaved(_changes.chests());
        m_visits.unsaved().markSaved(_changes.returns());
    }
}
