package fr.byxis.fireland.economy.token;

import fr.byxis.fireland.economy.Reason;
import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * The tokens of a player changed. The player may be disconnected.
 */
public class TokensChangedEvent extends Event
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID m_player;
    private final int m_amount;
    private final int m_balance;
    private final Reason m_reason;

    /**
     * Create the event.
     *
     * @param _player  the player
     * @param _amount  the tokens, negative if they were taken
     * @param _balance the new balance
     * @param _reason  why they moved
     */
    public TokensChangedEvent(UUID _player, int _amount, int _balance, Reason _reason)
    {
        this.m_player = _player;
        this.m_amount = _amount;
        this.m_balance = _balance;
        this.m_reason = _reason;
    }

    /**
     * Get the player whose tokens changed.
     *
     * @return the player
     */
    public UUID getPlayerId()
    {
        return m_player;
    }

    /**
     * Get the tokens that moved.
     *
     * @return the amount, negative if the tokens were taken
     */
    public int getAmount()
    {
        return m_amount;
    }

    /**
     * Get the balance after the change.
     *
     * @return the new balance
     */
    public int getBalance()
    {
        return m_balance;
    }

    /**
     * Get why the tokens moved.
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
