package fr.byxis.fireland.trade.skin;

import java.time.Instant;
import java.time.InstantSource;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalUnit;
import java.util.Optional;

/**
 * Choose the date of a rotation, which is always in the future.
 */
public class RotationDate
{
    private static final LocalTime FIRST_TIME = LocalTime.of(18, 0);

    private final InstantSource m_clock;
    private final ZoneId m_zone;

    /**
     * Create the rules.
     *
     * @param _clock the current time
     * @param _zone  the time zone of the staff
     */
    public RotationDate(InstantSource _clock, ZoneId _zone)
    {
        this.m_clock = _clock;
        this.m_zone = _zone;
    }

    /**
     * Propose a first date.
     *
     * @return tomorrow at 18:00
     */
    public Instant first()
    {
        return m_clock.instant().atZone(m_zone).toLocalDate().plusDays(1).atTime(FIRST_TIME).atZone(m_zone).toInstant();
    }

    /**
     * Move a date. A day keeps the same hour when the clocks change.
     *
     * @param _date   the date
     * @param _amount how much to move it, negative to come closer
     * @param _unit   the unit of the amount
     * @return the new date, or nothing if it would not be in the future
     */
    public Optional<Instant> move(Instant _date, int _amount, TemporalUnit _unit)
    {
        return Optional.of(_date.atZone(m_zone).plus(_amount, _unit).toInstant()).filter(m_clock.instant()::isBefore);
    }
}
