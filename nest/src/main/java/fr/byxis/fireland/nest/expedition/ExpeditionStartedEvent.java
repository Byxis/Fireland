package fr.byxis.fireland.nest.expedition;

import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.Nest;
import java.util.Set;
import java.util.UUID;
import org.bukkit.event.HandlerList;

/**
 * A group started an expedition.
 */
public class ExpeditionStartedEvent extends ExpeditionEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    /**
     * Create the event.
     *
     * @param _nest       the nest
     * @param _difficulty the difficulty
     * @param _players    the members at the start of the expedition
     */
    public ExpeditionStartedEvent(Nest _nest, Difficulty _difficulty, Set<UUID> _players)
    {
        super(_nest, _difficulty, _players);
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
