package fr.byxis.fireland.survival.infection;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * A player was healed by a remedy or by the staff. A death also ends an infection, but does not publish this event.
 */
public class PlayerCuredEvent extends PlayerEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final InfectionKind m_kind;

    /**
     * Create the event.
     *
     * @param _player the player
     * @param _kind   the infection
     */
    public PlayerCuredEvent(Player _player, InfectionKind _kind)
    {
        super(_player);
        this.m_kind = _kind;
    }

    /**
     * Get the infection.
     *
     * @return the infection
     */
    public InfectionKind getKind()
    {
        return m_kind;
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
