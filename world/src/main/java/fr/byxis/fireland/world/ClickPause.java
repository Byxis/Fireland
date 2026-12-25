package fr.byxis.fireland.world;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Keeps one click a second. A player who keeps the button pressed clicks several times a second.
 */
public class ClickPause
{
    /** How long the next clicks of a player are ignored. */
    public static final long TICKS = 20;

    private final Plugin m_plugin;
    private final Set<UUID> m_paused = new HashSet<>();

    /**
     * Create the pause, for nobody yet.
     *
     * @param _plugin the plugin that owns the ends of the pauses
     */
    public ClickPause(Plugin _plugin)
    {
        this.m_plugin = _plugin;
    }

    /**
     * Take a click into account.
     *
     * @param _player who clicked
     * @return whether the click must be ignored. Otherwise, the next ones are for a second
     */
    public boolean isPaused(Player _player)
    {
        UUID id = _player.getUniqueId();
        if (!m_paused.add(id))
        {
            return true;
        }
        m_plugin.getServer().getScheduler().runTaskLater(m_plugin, () -> m_paused.remove(id), TICKS);
        return false;
    }
}
