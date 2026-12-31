package fr.byxis.fireland.trade.workshop;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * A player learned a recipe with its plan, and earns the experience of its category.
 */
public class RecipeLearnedEvent extends PlayerEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final String m_item;
    private final int m_experience;

    /**
     * Create the event.
     *
     * @param _player the player
     * @param _item   the identifier of the item of the recipe
     * @param _experience the experience of the category
     */
    public RecipeLearnedEvent(Player _player, String _item, int _experience)
    {
        super(_player);
        this.m_item = _item;
        this.m_experience = _experience;
    }

    /**
     * Get the item of the recipe.
     *
     * @return its identifier
     */
    public String getItem()
    {
        return m_item;
    }

    /**
     * Get the experience that learning the recipe gives.
     *
     * @return the experience of the category
     */
    public int getExperience()
    {
        return m_experience;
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
