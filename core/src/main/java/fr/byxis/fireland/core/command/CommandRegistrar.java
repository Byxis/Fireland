package fr.byxis.fireland.core.command;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.plugin.Plugin;

/**
 * Register the commands with Paper, which needs no entry in plugin.yml.
 */
public class CommandRegistrar
{
    private final Plugin m_plugin;

    /**
     * Create the registrar.
     *
     * @param _plugin the plugin that owns the commands
     */
    public CommandRegistrar(Plugin _plugin)
    {
        this.m_plugin = _plugin;
    }

    /**
     * Register a command. Call it while the plugin starts. Paper registers it again after each data pack reload.
     *
     * @param _provider the command
     */
    public void register(CommandProvider _provider)
    {
        m_plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS,
                event -> event.registrar().register(_provider.build(), _provider.description(), _provider.aliases()));
    }
}
