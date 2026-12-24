package fr.byxis.fireland.hub;

import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.config.ConfigurationFile;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.chat.MentionListener;
import fr.byxis.fireland.hub.restart.PlannedRestart;
import fr.byxis.fireland.hub.restart.RestartCommand;
import fr.byxis.fireland.hub.restart.RestartSettings;
import java.time.InstantSource;
import java.util.List;
import org.bukkit.plugin.Plugin;

/**
 * What touches every module, or belongs to none of them. This is the only class that the plugin has to know: it creates
 * the others. For now it holds the mentions of the
 * chat and the planned restart. The other parts of the RFC follow, one at a time.
 */
public class HubModule
{
    private static final String FILE = "hub.yml";
    private static final long TICKS_PER_SECOND = 20;

    private final Plugin m_plugin;
    private final Messages m_messages;
    private final PlannedRestart m_restart;

    /**
     * Create the module.
     *
     * @param _plugin   the plugin that owns the listeners and the tasks
     * @param _messages the texts
     * @throws IllegalStateException if the file of the module has a mistake
     */
    public HubModule(Plugin _plugin, Messages _messages)
    {
        this.m_plugin = _plugin;
        this.m_messages = _messages;
        RestartSettings settings = RestartSettings.from(
                ConfigurationFile.load(_plugin.getDataPath(), FILE, HubModule.class.getClassLoader()));
        this.m_restart = new PlannedRestart(_plugin.getServer(), _plugin.getServer()::restart, _messages, settings,
                InstantSource.system());
    }

    /**
     * Start the listeners and the tasks.
     */
    public void start()
    {
        m_plugin.getServer().getPluginManager().registerEvents(new MentionListener(m_plugin.getServer()), m_plugin);
        m_plugin.getServer().getScheduler().runTaskTimer(m_plugin, m_restart::run, TICKS_PER_SECOND, TICKS_PER_SECOND);
    }

    /**
     * Get the commands of the module.
     *
     * @return the commands, to register
     */
    public List<CommandProvider> commands()
    {
        return List.of(new RestartCommand(m_restart, m_messages));
    }
}
