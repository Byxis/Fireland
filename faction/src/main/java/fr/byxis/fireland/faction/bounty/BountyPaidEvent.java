package fr.byxis.fireland.faction.bounty;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * A player received the bounty of the player they killed.
 */
public class BountyPaidEvent extends Event
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final Player m_killer;
    private final Player m_target;
    private final long m_amount;

    /**
     * Create the event.
     *
     * @param _killer who received the money
     * @param _target who died
     * @param _amount the money
     */
    public BountyPaidEvent(Player _killer, Player _target, long _amount)
    {
        this.m_killer = _killer;
        this.m_target = _target;
        this.m_amount = _amount;
    }

    /**
     * Get who received the money.
     *
     * @return the killer
     */
    public Player getKiller()
    {
        return m_killer;
    }

    /**
     * Get who had the bounty.
     *
     * @return the player who died
     */
    public Player getTarget()
    {
        return m_target;
    }

    /**
     * Get the money.
     *
     * @return the whole bounty
     */
    public long getAmount()
    {
        return m_amount;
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
