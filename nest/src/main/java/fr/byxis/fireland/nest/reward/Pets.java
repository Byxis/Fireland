package fr.byxis.fireland.nest.reward;

import fr.byxis.fireland.core.session.SessionStore;
import java.util.Objects;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

/**
 * Lets the connected players use the pets that they won. The permission is never stored: it comes from their successes, so a crash
 * cancels a pet together with the success that gave it.
 */
public class Pets implements Listener
{
    private final Plugin m_plugin;
    private final SessionStore<Completions> m_completions;

    /**
     * Create the listener.
     *
     * @param _plugin      the plugin that gives the permissions
     * @param _completions the successes of the connected players
     */
    public Pets(Plugin _plugin, SessionStore<Completions> _completions)
    {
        this.m_plugin = _plugin;
        this.m_completions = _completions;
    }

    /**
     * Give the pets back to a player who connects, before the other plugins look at the permissions. They end with the connection.
     *
     * @param _event the connection
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent _event)
    {
        Player player = _event.getPlayer();
        UUID uuid = player.getUniqueId();
        m_completions.find(uuid).orElse(Completions.NONE).nests().values().stream().map(Completion::pet)
                .filter(Objects::nonNull).distinct().forEach(pet -> give(player, pet));
    }

    void give(Player _player, String _pet)
    {
        _player.addAttachment(m_plugin, _pet, true);
    }
}
