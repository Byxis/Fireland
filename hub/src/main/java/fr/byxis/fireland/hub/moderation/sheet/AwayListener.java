package fr.byxis.fireland.hub.moderation.sheet;

import fr.byxis.fireland.core.session.PlayerDataSaveEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.WorldSaveEvent;

/**
 * Gives the changes that waited for a player, and saves the others with the world.
 */
public class AwayListener implements Listener
{
    private final AwayChanges m_changes;
    private final PlayerSheets m_sheets;

    /**
     * Create the listener.
     *
     * @param _changes the changes that wait
     * @param _sheets  the open sheets
     */
    public AwayListener(AwayChanges _changes, PlayerSheets _sheets)
    {
        this.m_changes = _changes;
        this.m_sheets = _sheets;
    }

    /**
     * Change the inventory of a player who comes back, before another listener reads it, and close their old sheet.
     *
     * @param _event the player who connects
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent _event)
    {
        m_changes.apply(_event.getPlayer());
        m_sheets.arrive(_event.getPlayer().getUniqueId());
    }

    /**
     * Put away what the moderators hold on their cursor, before the server writes the first world and the inventories.
     *
     * @param _event the save of one world
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onWorldSave(WorldSaveEvent _event)
    {
        m_sheets.clearCursors();
    }

    /**
     * Save the changes at the same moment as the inventories.
     *
     * @param _event the save, which concerns everybody
     */
    @EventHandler
    public void onSave(PlayerDataSaveEvent _event)
    {
        m_changes.save();
    }
}
