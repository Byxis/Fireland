package fr.byxis.fireland.hub.map;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Keeps the players outside while the real map changes, then tells the reviewers how it ended.
 */
public class UpdateListener implements Listener
{
    private final MapUpdater m_updater;
    private final Messages m_messages;

    /**
     * Create the listener.
     *
     * @param _updater  changes the map
     * @param _messages the texts
     */
    public UpdateListener(MapUpdater _updater, Messages _messages)
    {
        this.m_updater = _updater;
        this.m_messages = _messages;
    }

    /**
     * Ask a player to come back later. Their language is not known yet.
     *
     * @param _event the connection
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onLogin(AsyncPlayerPreLoginEvent _event)
    {
        if (!m_updater.state().isOpen())
        {
            _event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    m_messages.textInEveryLanguage(HubMessage.UPDATE_WAIT));
        }
    }

    /**
     * Tell a reviewer how the update ended.
     *
     * @param _event the player who connects
     */
    @EventHandler
    public void onJoin(PlayerJoinEvent _event)
    {
        Player player = _event.getPlayer();
        if (!player.hasPermission(HubPermission.MAP_PUBLISH.path()))
        {
            return;
        }
        if (m_updater.state() == UpdateState.DONE)
        {
            m_messages.success(player, HubMessage.UPDATE_DONE);
        }
        else if (m_updater.state() == UpdateState.FAILED)
        {
            m_messages.error(player, HubMessage.UPDATE_FAILED);
        }
        if (!m_updater.leftOut().isEmpty())
        {
            m_messages.error(player, HubMessage.UPDATE_LEFT_OUT,
                    Placeholder.unparsed("zones", String.join(", ", m_updater.leftOut())));
        }
    }
}
