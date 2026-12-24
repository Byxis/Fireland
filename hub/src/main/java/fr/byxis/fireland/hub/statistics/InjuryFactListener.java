package fr.byxis.fireland.hub.statistics;

import fr.byxis.fireland.analytics.fact.PlayerFacts;
import fr.byxis.fireland.survival.injury.LegBrokenEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Keep where the legs break, to find the dangerous places of the map.
 */
public class InjuryFactListener implements Listener
{
    private final PlayerFacts m_facts;

    /**
     * Create the listener.
     *
     * @param _facts where the facts are recorded
     */
    public InjuryFactListener(PlayerFacts _facts)
    {
        this.m_facts = _facts;
    }

    /**
     * Record a broken leg.
     *
     * @param _event the injury
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onLegBroken(LegBrokenEvent _event)
    {
        m_facts.record(InjuryFactType.LEG_BROKEN, _event.getPlayer(), null);
    }
}
