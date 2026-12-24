package fr.byxis.fireland.nest.expedition;

import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.reward.GivenReward;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.event.HandlerList;

/**
 * A group reached the end of a nest. A side mission does not publish it again.
 */
public class ExpeditionWonEvent extends ExpeditionEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final Duration m_duration;
    private final Map<UUID, GivenReward> m_rewards;

    /**
     * Create the event.
     *
     * @param _nest       the nest
     * @param _difficulty the difficulty
     * @param _players    the members at the start of the expedition
     * @param _duration   the time since the start
     * @param _rewards    what each player received
     */
    public ExpeditionWonEvent(Nest _nest, Difficulty _difficulty, Set<UUID> _players, Duration _duration,
            Map<UUID, GivenReward> _rewards)
    {
        super(_nest, _difficulty, _players);
        this.m_duration = _duration;
        this.m_rewards = Map.copyOf(_rewards);
    }

    /**
     * Get the time since the start.
     *
     * @return the duration
     */
    public Duration getDuration()
    {
        return m_duration;
    }

    /**
     * Get what each member still alive received.
     *
     * @return the rewards of each player
     */
    public Map<UUID, GivenReward> getRewards()
    {
        return m_rewards;
    }

    @Override
    public HandlerList getHandlers()
    {
        return HANDLERS;
    }

    /**
     * Get the listeners of this event. The server needs this method.
     *
     * @return the listeners
     */
    public static HandlerList getHandlerList()
    {
        return HANDLERS;
    }
}
