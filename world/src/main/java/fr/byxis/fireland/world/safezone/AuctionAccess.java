package fr.byxis.fireland.world.safezone;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.plugin.Plugin;

/**
 * The right to sell in the auctions, given for the time of a visit. Paper keeps it in memory, so a crash never leaves it to
 * a player.
 */
public class AuctionAccess
{
    /** The permission of CrazyAuctions. */
    static final String PERMISSION = "crazyauctions.sell";

    private final Plugin m_plugin;
    private final Map<UUID, PermissionAttachment> m_given = new HashMap<>();

    /**
     * Create the access, without any player.
     *
     * @param _plugin the plugin that gives the permission
     */
    public AuctionAccess(Plugin _plugin)
    {
        this.m_plugin = _plugin;
    }

    /**
     * Let a player sell.
     *
     * @param _player the player
     */
    public void open(Player _player)
    {
        m_given.computeIfAbsent(_player.getUniqueId(), player -> _player.addAttachment(m_plugin, PERMISSION, true));
    }

    /**
     * Take back the right to sell, if it was given here.
     *
     * @param _player the player
     */
    public void close(Player _player)
    {
        PermissionAttachment given = m_given.remove(_player.getUniqueId());
        if (given != null)
        {
            given.remove();
        }
    }
}
