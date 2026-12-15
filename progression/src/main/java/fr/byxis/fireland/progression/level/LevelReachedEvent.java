package fr.byxis.fireland.progression.level;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * A player reached a higher level. Several levels at once give one event.
 */
public class LevelReachedEvent extends PlayerEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final int m_previousLevel;
    private final int m_level;

    /**
     * Create the event.
     *
     * @param _player        the player
     * @param _previousLevel the level before
     * @param _level         the new level
     */
    public LevelReachedEvent(Player _player, int _previousLevel, int _level)
    {
        super(_player);
        this.m_previousLevel = _previousLevel;
        this.m_level = _level;
    }

    /**
     * Get the level before.
     *
     * @return the level before
     */
    public int getPreviousLevel()
    {
        return m_previousLevel;
    }

    /**
     * Get the new level.
     *
     * @return the new level
     */
    public int getLevel()
    {
        return m_level;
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
