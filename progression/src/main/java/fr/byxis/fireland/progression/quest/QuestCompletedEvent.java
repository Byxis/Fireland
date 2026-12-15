package fr.byxis.fireland.progression.quest;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * A player finished a quest and received its reward.
 */
public class QuestCompletedEvent extends PlayerEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final Quest m_quest;

    /**
     * Create the event.
     *
     * @param _player the player
     * @param _quest  the finished quest
     */
    public QuestCompletedEvent(Player _player, Quest _quest)
    {
        super(_player);
        this.m_quest = _quest;
    }

    /**
     * Get the finished quest.
     *
     * @return the finished quest
     */
    public Quest getQuest()
    {
        return m_quest;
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
