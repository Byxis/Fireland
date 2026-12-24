package fr.byxis.fireland.faction.bunker;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * The bunker of each faction, in memory. Call it on the main thread.
 */
public class Bunkers
{
    private final BunkerRules m_rules;
    private final Clock m_clock;
    private final Map<Integer, Bunker> m_byFaction = new HashMap<>();
    private final Unsaved<Integer, Bunker> m_unsaved = new Unsaved<>();

    /**
     * Create the list, which is empty until it is loaded.
     *
     * @param _rules what the bunkers make
     * @param _clock gives the hour
     */
    public Bunkers(BunkerRules _rules, Clock _clock)
    {
        this.m_rules = _rules;
        this.m_clock = _clock;
    }

    /**
     * Receive the stored bunkers. The machines that are new in the file start now.
     *
     * @param _bunkers the bunkers
     */
    void load(Collection<Bunker> _bunkers)
    {
        for (Bunker stored : _bunkers)
        {
            Bunker bunker = stored.withEveryStock(m_rules, now());
            m_byFaction.put(bunker.faction(), bunker);
            if (!bunker.equals(stored))
            {
                m_unsaved.put(bunker.faction(), bunker);
            }
        }
    }

    /**
     * Get the hour. The database keeps no smaller part than a second.
     *
     * @return the hour
     */
    Instant now()
    {
        return m_clock.instant().truncatedTo(ChronoUnit.SECONDS);
    }

    /**
     * Find the bunker of a faction.
     *
     * @param _faction the number of the faction
     * @return the bunker, or empty if nobody visited it yet
     */
    public Optional<Bunker> find(int _faction)
    {
        return Optional.ofNullable(m_byFaction.get(_faction));
    }

    /**
     * Get every bunker.
     *
     * @return the bunkers, in no order
     */
    public List<Bunker> all()
    {
        return List.copyOf(m_byFaction.values());
    }

    /**
     * Get the bunker of a faction, or create it at the lowest free place.
     *
     * @param _faction the number of the faction
     * @return the bunker
     */
    public Bunker findOrCreate(int _faction)
    {
        return find(_faction).orElseGet(() ->
        {
            Bunker bunker = new Bunker(_faction, nextPlace(), 1, BunkerSkin.DEFAULT, null, Map.of())
                    .withEveryStock(m_rules, now());
            put(bunker);
            return bunker;
        });
    }

    /**
     * Get the place of the next bunker, which is the lowest free one.
     *
     * @return the number of the place
     */
    int nextPlace()
    {
        Set<Integer> taken = m_byFaction.values().stream().map(Bunker::place).collect(Collectors.toSet());
        return IntStream.iterate(1, number -> number + 1).filter(number -> !taken.contains(number)).findFirst()
                .orElseThrow();
    }

    /**
     * Replace the bunker of a faction.
     *
     * @param _bunker the changed bunker
     */
    void put(Bunker _bunker)
    {
        m_byFaction.put(_bunker.faction(), _bunker);
        m_unsaved.put(_bunker.faction(), _bunker);
    }

    /**
     * Remove the bunker of a faction, so its place is free.
     *
     * @param _faction the number of the faction
     */
    void remove(int _faction)
    {
        m_byFaction.remove(_faction);
        m_unsaved.remove(_faction);
    }

    /**
     * Get what must be saved.
     *
     * @return the changes
     */
    Unsaved<Integer, Bunker> unsaved()
    {
        return m_unsaved;
    }
}
