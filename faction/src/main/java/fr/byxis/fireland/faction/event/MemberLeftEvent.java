package fr.byxis.fireland.faction.event;

import fr.byxis.fireland.faction.Faction;
import java.util.UUID;
import org.bukkit.event.HandlerList;

/**
 * A player is no longer in a faction.
 */
public class MemberLeftEvent extends FactionEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID m_player;
    private final Reason m_reason;

    /**
     * Create the event.
     *
     * @param _faction the faction, without the player unless it was disbanded
     * @param _player  the player
     * @param _reason  why
     */
    public MemberLeftEvent(Faction _faction, UUID _player, Reason _reason)
    {
        super(_faction);
        this.m_player = _player;
        this.m_reason = _reason;
    }

    /**
     * Get the player, who may not be connected.
     *
     * @return the player
     */
    public UUID getPlayerId()
    {
        return m_player;
    }

    /**
     * Get why the player is no longer there.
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

    /**
     * Why a player is no longer in a faction.
     */
    public enum Reason
    {
        /** The player left. */
        LEFT,
        /** Another member or the staff removed the player. */
        KICKED,
        /** The faction no longer exists. */
        DISBANDED
    }
}
