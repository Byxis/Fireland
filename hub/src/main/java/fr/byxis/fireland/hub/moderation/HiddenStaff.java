package fr.byxis.fireland.hub.moderation;

import fr.byxis.fireland.hub.HubPermission;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Hides a moderator from the players, but not from the rest of the staff.
 */
public class HiddenStaff
{
    private final Plugin m_plugin;
    private final Server m_server;

    /**
     * Create the service.
     *
     * @param _plugin the plugin that hides the players
     */
    public HiddenStaff(Plugin _plugin)
    {
        this.m_plugin = _plugin;
        this.m_server = _plugin.getServer();
    }

    /**
     * Hide a moderator from every connected player, and show them to those who joined the staff.
     *
     * @param _moderator the moderator in the mode
     */
    public void hide(Player _moderator)
    {
        m_server.getOnlinePlayers().forEach(viewer -> hide(_moderator, viewer));
    }

    /**
     * Hide a moderator from a player who is not in the staff.
     *
     * @param _moderator the moderator in the mode
     * @param _viewer    the player
     */
    public void hide(Player _moderator, Player _viewer)
    {
        if (_viewer.equals(_moderator))
        {
            return;
        }
        if (_viewer.hasPermission(HubPermission.STAFF_MODE.path()))
        {
            _viewer.showPlayer(m_plugin, _moderator);
        }
        else
        {
            _viewer.hidePlayer(m_plugin, _moderator);
        }
    }

    /**
     * Show a moderator to everyone again.
     *
     * @param _moderator the moderator who left the mode
     */
    public void show(Player _moderator)
    {
        m_server.getOnlinePlayers().forEach(viewer -> viewer.showPlayer(m_plugin, _moderator));
    }
}
