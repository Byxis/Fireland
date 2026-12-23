package fr.byxis.fireland.core.session;

import java.util.Optional;
import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * The world and the inventories are being saved, for every player or for one who leaves. Listen to it to save data that is
 * not in a {@link SessionStore}, so a crash brings everything back to the same moment. A listener must read its data before
 * it returns, and write it later, off the main thread. Paper sends no event to a plugin that stops, so the owner of the
 * data also saves it when the server stops.
 */
public class PlayerDataSaveEvent extends Event
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final Optional<UUID> m_player;

    /**
     * Create the event for the save of every player.
     */
    public PlayerDataSaveEvent()
    {
        this.m_player = Optional.empty();
    }

    /**
     * Create the event for the save of one player.
     *
     * @param _player the player who leaves
     */
    public PlayerDataSaveEvent(UUID _player)
    {
        this.m_player = Optional.of(_player);
    }

    /**
     * Get the only player to save.
     *
     * @return the player who leaves, or empty to save everything
     */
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
