package fr.byxis.fireland.economy.wallet;

import fr.byxis.fireland.economy.Reason;
import java.math.BigDecimal;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * Fireland changed the pocket money of a player. What the other plugins do is not announced.
 */
public class MoneyChangedEvent extends PlayerEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final BigDecimal m_amount;
    private final Reason m_reason;

    /**
     * Create the event.
     *
     * @param _player the player
     * @param _amount the money, negative if it was taken
     * @param _reason why it moved
     */
    public MoneyChangedEvent(Player _player, BigDecimal _amount, Reason _reason)
    {
        super(_player);
        this.m_amount = _amount;
        this.m_reason = _reason;
    }

    /**
     * Get the money that moved.
     *
     * @return the amount, negative if the money was taken
     */
    public BigDecimal getAmount()
    {
        return m_amount;
    }

    /**
     * Get why the money moved.
     *
     * @return the reason
     */
    public Reason getReason()
    {
        return m_reason;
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
