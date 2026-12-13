package fr.byxis.fireland.core.session;

import fr.byxis.fireland.core.persistence.RepositoryException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A repository in memory that can be broken on purpose.
 */
class MemoryRepository implements PlayerDataRepository<Integer>
{
    private final Map<UUID, Integer> m_rows = new HashMap<>();
    private boolean m_broken;
    private int m_saveCount;

    @Override
    public synchronized Integer load(UUID _uuid)
    {
        failIfBroken();
        return m_rows.getOrDefault(_uuid, 0);
    }

    @Override
    public synchronized void save(UUID _uuid, Integer _data)
    {
        failIfBroken();
        m_rows.put(_uuid, _data);
        m_saveCount++;
    }

    private void failIfBroken()
    {
        if (m_broken)
        {
            throw new RepositoryException("The database is broken", new IllegalStateException());
        }
    }

    synchronized void setBroken(boolean _broken)
    {
        this.m_broken = _broken;
    }

    synchronized Integer row(UUID _uuid)
    {
        return m_rows.get(_uuid);
    }

    synchronized int saveCount()
    {
        return m_saveCount;
    }
}
