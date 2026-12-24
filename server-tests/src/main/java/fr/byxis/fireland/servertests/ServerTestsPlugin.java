package fr.byxis.fireland.servertests;

import fr.byxis.fireland.core.command.CommandCase;
import fr.byxis.fireland.core.command.CommandRegistrar;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * A plugin beside Fireland that only a test server loads. It refuses to start without the system property
 * {@value #PROPERTY}, so its jar does nothing if it is copied to another server by mistake.
 */
public class ServerTestsPlugin extends JavaPlugin
{
    /** The system property that a test server sets to true. */
    static final String PROPERTY = "fireland.servertests";

    private static final int CRASH_STATUS = 137;

    @Override
    public void onEnable()
    {
        if (!Boolean.getBoolean(PROPERTY))
        {
            getLogger().severe("This is not a test server, so the test commands stay off. Remove this jar.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        EmptyWorlds.load();
        CrashSwitch crashSwitch = new CrashSwitch(() -> Runtime.getRuntime().halt(CRASH_STATUS));
        getServer().getPluginManager().registerEvents(crashSwitch, this);
        new CommandRegistrar(this, new CommandCase()).register(new ServerTestCommand(crashSwitch));
    }
}
