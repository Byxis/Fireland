package fr.byxis.fireland.analytics.fact;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

/**
 * Delete the facts that are too old to help, a few at a time so the other queries never wait for long.
 */
public class FactRetention
{
    private static final int YEARS = 2;

    private final FactRepository m_repository;
    private final Clock m_clock;
    private final int m_groupSize;

    /**
     * Create the cleaner.
     *
     * @param _repository the stored facts
     * @param _clock      gives the current date
     * @param _groupSize  how many facts are deleted at once
     */
    public FactRetention(FactRepository _repository, Clock _clock, int _groupSize)
    {
        this.m_repository = _repository;
        this.m_clock = _clock;
        this.m_groupSize = _groupSize;
    }

    /**
     * Delete every fact older than two years. Call it off the main thread.
     *
     * @return how many facts were deleted
     */
    public int deleteExpired()
    {
        Instant limit = m_clock.instant().atOffset(ZoneOffset.UTC).minusYears(YEARS).toInstant();
        int total = 0;
        int deleted;
        do
        {
            deleted = m_repository.deleteBefore(limit, m_groupSize);
            total += deleted;
        }
        while (deleted == m_groupSize);
        return total;
    }
}
