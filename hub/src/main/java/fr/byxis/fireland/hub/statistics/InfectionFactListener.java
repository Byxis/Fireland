package fr.byxis.fireland.hub.statistics;

import fr.byxis.fireland.analytics.fact.PlayerFacts;
import fr.byxis.fireland.survival.infection.PlayerCuredEvent;
import fr.byxis.fireland.survival.infection.PlayerInfectedEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Keep who is infected and who is healed, to see if the infection is too hard.
 */
public class InfectionFactListener implements Listener
{
    private final PlayerFacts m_facts;

    /**
     * Create the listener.
     *
     * @param _facts where the facts are recorded
     */
    public InfectionFactListener(PlayerFacts _facts)
    {
        this.m_facts = _facts;
    }

    /**
     * Record an infection.
     *
     * @param _event the infection
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onInfected(PlayerInfectedEvent _event)
    {
        m_facts.record(InfectionFactType.INFECTION_CAUGHT, _event.getPlayer(), _event.getKind().name());
    }

    /**
     * Record a healing.
     *
     * @param _event the healing
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onCured(PlayerCuredEvent _event)
    {
        m_facts.record(InfectionFactType.INFECTION_CURED, _event.getPlayer(), _event.getKind().name());
    }
}
