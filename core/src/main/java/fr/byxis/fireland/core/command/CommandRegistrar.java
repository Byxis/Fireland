package fr.byxis.fireland.core.command;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.plugin.Plugin;

/**
 * Register the commands with Paper, which needs no entry in plugin.yml.
 */
public class CommandRegistrar
{
    private final Plugin m_plugin;
    private final CommandCase m_case;

    /**
     * Create the registrar.
     *
     * @param _plugin the plugin that owns the commands
     * @param _case   what corrects the capital letters, which learns each command
     */
    public CommandRegistrar(Plugin _plugin, CommandCase _case)
    {
        this.m_plugin = _plugin;
        this.m_case = _case;
    }

    /**
     * Register a command. Call it while the plugin starts. Paper registers it again after each data pack reload.
     *
     * @param _provider the command
     */
    public void register(CommandProvider _provider)
    {
        m_case.add(_provider.build(), _provider.aliases());
        m_plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS,
                event -> event.registrar().register(_provider.build(), _provider.description(), _provider.aliases()));
    }
}
