package fr.byxis.fireland.faction.bunker;

import static fr.byxis.fireland.common.message.Placeholders.number;

import java.time.Duration;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Builds a bunker again after a new level or a new look. Those who are inside are warned, then taken out.
 */
public class BunkerWorks
{
    private static final Duration WARNING = Duration.ofSeconds(10);

    private final Bunkers m_bunkers;
    private final BunkerSites m_sites;
    private final Visits m_visits;
    private final BiConsumer<Duration, Runnable> m_scheduler;

    /**
     * Create the works.
     *
     * @param _bunkers   the bunkers
     * @param _sites     the blocks of the bunkers
     * @param _visits    who is inside
     * @param _scheduler runs something on the main thread after a delay
     */
    public BunkerWorks(Bunkers _bunkers, BunkerSites _sites, Visits _visits, BiConsumer<Duration, Runnable> _scheduler)
    {
        this.m_bunkers = _bunkers;
        this.m_sites = _sites;
        this.m_visits = _visits;
        this.m_scheduler = _scheduler;
    }

    /**
     * Close the bunker at once, and build it after the warning. If the server stops before, the first visit after the start
     * builds it.
     *
     * @param _faction the number of the faction
     */
    void start(int _faction)
    {
        m_sites.close(_faction);
        m_visits.tell(_faction, BunkerMessage.WORKS_SOON, number("seconds", WARNING.toSeconds()));
        m_scheduler.accept(WARNING, () -> finish(_faction));
    }

    /**
     * Do something for a player when the bunker is ready. If nobody visited it yet, this builds it.
     *
     * @param _faction the number of the faction
     * @param _player  the player
     * @param _action  what to do, even if the bunker could not be built
     */
    void whenReady(int _faction, UUID _player, Runnable _action)
    {
        m_sites.whenOpen(_faction, _player, _action);
        if (!m_sites.isClosed(_faction))
        {
            build(_faction);
        }
    }

    private void finish(int _faction)
    {
        m_visits.expelAll(_faction);
        build(_faction);
    }

    private void build(int _faction)
    {
        m_bunkers.find(_faction).ifPresent(m_sites::build);
    }
}
