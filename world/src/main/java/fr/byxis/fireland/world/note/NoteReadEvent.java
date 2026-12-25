package fr.byxis.fireland.world.note;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * A player opened a note that has a name. A note without a name is never announced.
 */
public class NoteReadEvent extends PlayerEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final String m_note;

    /**
     * Create the event.
     *
     * @param _player the player
     * @param _note   the name of the note
     */
    public NoteReadEvent(Player _player, String _note)
    {
        super(_player);
        this.m_note = _note;
    }

    /**
     * Get the note.
     *
     * @return its name
     */
    public String getNote()
    {
        return m_note;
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
