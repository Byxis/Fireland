package fr.byxis.fireland.progression.nation;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/**
 * A player reached a higher rank in their nation.
 */
public class RankReachedEvent extends PlayerEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final Nation m_nation;
    private final int m_rank;

    /**
     * Create the event.
     *
     * @param _player the player
     * @param _nation the nation
     * @param _rank   the new rank
     */
    public RankReachedEvent(Player _player, Nation _nation, int _rank)
    {
        super(_player);
        this.m_nation = _nation;
        this.m_rank = _rank;
    }

    /**
     * Get the nation.
     *
     * @return the nation
     */
    public Nation getNation()
    {
        return m_nation;
    }

    /**
     * Get the new rank.
     *
     * @return the new rank
     */
    public int getRank()
    {
        return m_rank;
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
