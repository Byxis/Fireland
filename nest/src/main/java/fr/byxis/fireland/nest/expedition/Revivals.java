package fr.byxis.fireland.nest.expedition;

import java.util.HashMap;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.plugin.Plugin;

/**
 * Takes away the right to revive a friend. It is only done in the memory of the server, for a player who is connected, so a
 * crash can never leave a player without it.
 */
public class Revivals
{
    private final Plugin m_plugin;
    private final String m_permission;
    private final Map<Player, PermissionAttachment> m_forbidden = new HashMap<>();

    /**
     * Create the service.
     *
     * @param _plugin     the plugin that owns the change
     * @param _permission what a player needs to revive another one
     */
    public Revivals(Plugin _plugin, String _permission)
    {
        this.m_plugin = _plugin;
        this.m_permission = _permission;
    }

    /**
     * Forbid the revival.
     *
     * @param _player who cannot revive a friend any more
     */
    public void forbid(Player _player)
    {
        m_forbidden.computeIfAbsent(_player, player -> player.addAttachment(m_plugin, m_permission, false));
    }

    /**
     * Give the revival back, if it was forbidden.
     *
     * @param _player the player
     */
    public void allow(Player _player)
    {
        PermissionAttachment attachment = m_forbidden.remove(_player);
        if (attachment != null)
        {
            attachment.remove();
        }
    }
}
