package fr.byxis.fireland.hub.statistics;

import fr.byxis.fireland.analytics.fact.FactPosition;
import fr.byxis.fireland.analytics.fact.PlayerFacts;
import fr.byxis.fireland.nest.definition.Entrance;
import fr.byxis.fireland.nest.expedition.ExpeditionEvent;
import fr.byxis.fireland.nest.expedition.ExpeditionLostEvent;
import fr.byxis.fireland.nest.expedition.ExpeditionStartedEvent;
import fr.byxis.fireland.nest.expedition.ExpeditionWonEvent;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.Nullable;

/**
 * Keep the expeditions, to know which nest is too hard, too long or never played. The rewards are already among the facts of the
 * economy.
 */
public class NestFactListener implements Listener
{
    private final PlayerFacts m_facts;

    /**
     * Create the listener.
     *
     * @param _facts where the facts are recorded
     */
    public NestFactListener(PlayerFacts _facts)
    {
        this.m_facts = _facts;
    }

    /**
     * Record a start.
     *
     * @param _event the start
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onStart(ExpeditionStartedEvent _event)
    {
        record(NestFactType.NEST_STARTED, _event, null);
    }

    /**
     * Record a success.
     *
     * @param _event the success
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onSuccess(ExpeditionWonEvent _event)
    {
        record(NestFactType.NEST_WON, _event, _event.getDuration());
    }

    /**
     * Record a failure.
     *
     * @param _event the failure
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onFailure(ExpeditionLostEvent _event)
    {
        record(NestFactType.NEST_LOST, _event, _event.getDuration());
    }

    /**
     * Record a fact for each player, even for those who died or left. The place is the entrance of the nest, to show it on the
     * maps of the main world.
     *
     * @param _type     the kind of fact
     * @param _event    the expedition
     * @param _duration how long it lasted, or null
     */
    private void record(NestFactType _type, ExpeditionEvent _event, @Nullable Duration _duration)
    {
        Entrance entrance = _event.getNest().entrance();
        FactPosition position = new FactPosition(entrance.world(), entrance.at().blockX(), entrance.at().blockY(),
                entrance.at().blockZ());
        String subject = _event.getNest().id() + " " + _event.getDifficulty().name();
        BigDecimal seconds = _duration == null ? null : BigDecimal.valueOf(_duration.toSeconds());
        for (UUID player : _event.getPlayers())
        {
            m_facts.record(_type, player, position, subject, seconds);
        }
    }
}
