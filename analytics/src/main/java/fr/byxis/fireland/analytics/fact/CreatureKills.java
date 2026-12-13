package fr.byxis.fireland.analytics.fact;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Count the creatures killed by each player, then record one fact for each kind of creature. The players kill too many
 * of them to write a fact each time. Use it on the main thread only.
 */
public class CreatureKills
{
    private final PlayerFacts m_facts;
    private final Map<Killed, Total> m_totals = new HashMap<>();

    /**
     * Create the counter.
     *
     * @param _facts where the totals are recorded
     */
    public CreatureKills(PlayerFacts _facts)
    {
        this.m_facts = _facts;
    }

    /**
     * Count one kill.
     *
     * @param _player   who killed the creature
     * @param _creature the kind of creature
     * @param _position where the player was
     */
    public void add(UUID _player, String _creature, FactPosition _position)
    {
        m_totals.merge(new Killed(_player, _creature), new Total(1, _position),
                (total, kill) -> new Total(total.count() + kill.count(), kill.position()));
    }

    /**
     * Record the totals since the last time, each at the place of its last kill, and start again from zero.
     */
    public void record()
    {
        m_totals.forEach((killed, total) -> m_facts.record(PlayerFactType.CREATURE_KILLED, killed.player(),
                total.position(), killed.creature(), BigDecimal.valueOf(total.count())));
        m_totals.clear();
    }

    private record Killed(UUID player, String creature)
    {
    }

    private record Total(int count, FactPosition position)
    {
    }
}
