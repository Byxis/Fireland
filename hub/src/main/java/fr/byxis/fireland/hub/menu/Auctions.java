package fr.byxis.fireland.hub.menu;

import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.plugin.Plugin;

/**
 * Open the auctions of the CrazyAuctions plugin. A player only has its permission while this runs, so the command stays
 * closed away from the steward.
 */
public class Auctions
{
    /** The name of the plugin that owns the auctions. */
    public static final String PLUGIN = "CrazyAuctions";

    static final String PERMISSION = "crazyauctions.access";
    private static final String COMMAND = "ah";

    private final Plugin m_plugin;

    /**
     * Create the access.
     *
     * @param _plugin the plugin that gives the permission
     */
    public Auctions(Plugin _plugin)
    {
        this.m_plugin = _plugin;
    }

    /**
     * Open the auctions.
     *
     * @param _player who reads them
     */
    public void open(Player _player)
    {
        PermissionAttachment access = _player.addAttachment(m_plugin, PERMISSION, true);
        try
        {
            _player.performCommand(COMMAND);
        }
        finally
        {
            access.remove();
        }
    }
}
