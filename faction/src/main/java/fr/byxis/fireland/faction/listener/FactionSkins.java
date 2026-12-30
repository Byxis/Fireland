package fr.byxis.fireland.faction.listener;

import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Perk;
import fr.byxis.fireland.faction.event.MemberJoinedEvent;
import fr.byxis.fireland.faction.event.MemberLeftEvent;
import fr.byxis.fireland.faction.event.PerkBoughtEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.plugin.Plugin;

/**
 * Give the skins of the factions to the connected members. The permission is never stored, so it disappears with the
 * faction.
 */
public class FactionSkins implements Listener
{
    private final Plugin m_plugin;
    private final Factions m_factions;
    private final String m_permission;
    private final Map<UUID, PermissionAttachment> m_given = new HashMap<>();

    /**
     * Create the listener.
     *
     * @param _plugin     the plugin that gives the permission
     * @param _factions   the factions
     * @param _permission the permission of the faction skins
     */
    public FactionSkins(Plugin _plugin, Factions _factions, String _permission)
    {
        this.m_plugin = _plugin;
        this.m_factions = _factions;
        this.m_permission = _permission;
    }

    /**
     * Give the skins to a player who connects.
     *
     * @param _event the connection
     */
    @EventHandler
    public void onJoin(PlayerJoinEvent _event)
    {
        update(_event.getPlayer());
    }

    /**
     * Forget a player who leaves the server, because the permission ends with the connection.
     *
     * @param _event the disconnection
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent _event)
    {
        m_given.remove(_event.getPlayer().getUniqueId());
    }

    /**
     * Give the skins to a new member.
     *
     * @param _event the arrival
     */
    @EventHandler
    public void onMemberJoin(MemberJoinedEvent _event)
    {
        update(_event.getPlayerId());
    }

    /**
     * Take the skins back from a player who has no faction any more.
     *
     * @param _event the departure
     */
    @EventHandler
    public void onMemberLeave(MemberLeftEvent _event)
    {
        update(_event.getPlayerId());
    }

    /**
     * Give the skins to every member as soon as they are bought.
     *
     * @param _event the purchase
     */
    @EventHandler
    public void onPerk(PerkBoughtEvent _event)
    {
        if (_event.getPerk() == Perk.SKINS)
        {
            _event.getFaction().members().keySet().forEach(this::update);
        }
    }

    private void update(UUID _player)
    {
        Optional.ofNullable(Bukkit.getPlayer(_player)).ifPresent(this::update);
    }

    private void update(Player _player)
    {
        Optional.ofNullable(m_given.remove(_player.getUniqueId())).ifPresent(PermissionAttachment::remove);
        if (m_factions.factionOf(_player.getUniqueId()).filter(faction -> faction.owns(Perk.SKINS)).isPresent())
        {
            m_given.put(_player.getUniqueId(), _player.addAttachment(m_plugin, m_permission, true));
        }
    }
}
