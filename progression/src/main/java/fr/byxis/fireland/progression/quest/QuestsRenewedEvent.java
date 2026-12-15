package fr.byxis.fireland.progression.quest;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * A player received the quests of a new day.
 */
public class QuestsRenewedEvent extends PlayerEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final boolean m_bonusGiven;

    /**
     * Create the event.
     *
     * @param _player     the player
     * @param _bonusGiven whether the bonus of the day before was given at the same time
     */
    public QuestsRenewedEvent(Player _player, boolean _bonusGiven)
    {
        super(_player);
        this.m_bonusGiven = _bonusGiven;
    }

    /**
     * Get whether the bonus of the day before was given at the same time.
     *
     * @return whether the bonus of the day before was given at the same time
     */
    public boolean isBonusGiven()
    {
        return m_bonusGiven;
    }

    @Override
    public HandlerList getHandlers()
    {
        return HANDLERS;
    }

    /**
     * Get the handlers, as Bukkit needs it.
     *
     * @return the handlers
     */
    public static HandlerList getHandlerList()
    {
        return HANDLERS;
    }
}
