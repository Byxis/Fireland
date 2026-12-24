package fr.byxis.fireland.faction.event;

import fr.byxis.fireland.faction.Faction;
import java.util.UUID;
import org.bukkit.event.HandlerList;

/**
 * A player joined a faction that already existed.
 */
public class MemberJoinedEvent extends FactionEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID m_player;

    /**
     * Create the event.
     *
     * @param _faction the faction, with the player
     * @param _player  the player
     */
    public MemberJoinedEvent(Faction _faction, UUID _player)
    {
        super(_faction);
        this.m_player = _player;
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
