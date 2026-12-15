package fr.byxis.fireland.analytics.fact;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Add up what happens too often to write a fact each time, such as kills of creatures or shots, then record one fact for
 * each player, type and subject. Use it on the main thread only.
 */
public class FactTotals
{
    private final PlayerFacts m_facts;
    private final Map<Key, Total> m_totals = new HashMap<>();

    /**
     * Create the totals.
     *
     * @param _facts where the totals are recorded
     */
    public FactTotals(PlayerFacts _facts)
    {
        this.m_facts = _facts;
    }

    /**
     * Add an amount to a total.
     *
     * @param _type     the kind of fact
     * @param _player   who it happened to
     * @param _subject  what it is about
     * @param _amount   what to add, such as 1 for one kill
     * @param _position where the player was
     */
    public void add(FactType _type, UUID _player, String _subject, BigDecimal _amount, FactPosition _position)
    {
        m_totals.merge(new Key(_type, _player, _subject), new Total(_amount, _position),
                (total, added) -> new Total(total.amount().add(added.amount()), added.position()));
    }

    /**
     * Record the totals since the last time, each at the place of its last addition, and start again from zero.
     */
    public void record()
    {
        m_totals.forEach((key, total) -> m_facts.record(key.type(), key.player(), total.position(), key.subject(),
                total.amount()));
        m_totals.clear();
    }

    private record Key(FactType type, UUID player, String subject)
    {
    }

    private record Total(BigDecimal amount, FactPosition position)
    {
    }
}
