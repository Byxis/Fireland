package fr.byxis.fireland.core.session;

import java.util.Optional;
import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Everything is being saved in this tick: the worlds, the inventories and the data of every player. It happens with the main
 * world and when a player leaves. Listen to it to save all the data that is not in a {@link SessionStore}, never a part of
 * it, so a crash brings everything back to the same moment. A listener must read its data before it returns, and write it
 * later, off the main thread. Paper sends no event to a plugin that stops, so the owner of the data also saves it when the
 * server stops.
 */
public class PlayerDataSaveEvent extends Event
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final Optional<UUID> m_player;

    /**
     * Create the event.
     */
    public PlayerDataSaveEvent()
    {
        this.m_player = Optional.empty();
    }

    /**
     * Create the event for the save of one player.
     *
     * @param _player the player who leaves
     * @deprecated a save always concerns everybody
     */
    @Deprecated
    public PlayerDataSaveEvent(UUID _player)
    {
        this.m_player = Optional.of(_player);
    }

    /**
     * Get the only player to save.
     *
     * @return always empty when the server saves
     * @deprecated a save always concerns everybody, so save everything
     */
    @Deprecated
    public Optional<UUID> getPlayerId()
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
