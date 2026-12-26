package fr.byxis.fireland;

import fr.byxis.db.DatabaseManager;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.EconomyModule;
import fr.byxis.fireland.economy.wallet.VaultEconomy;
import fr.byxis.fireland.progression.ProgressionModule;
import fr.byxis.player.shop.ShopCommandManager;
import fr.byxis.player.shop.ShopEventManager;
import fr.byxis.player.workshop.WorkshopManager;
import fr.byxis.player.workshop.WorkshopManagerEvent;
import fr.byxis.player.workshop.WorkshopManagerTabCompleter;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * The plugin. It starts and stops the modules, and holds no rule of the game. The shops and the workshop are the only parts
 * that are not a module yet: they read the others with the static methods, which leave with them.
 */
public class Fireland extends JavaPlugin
{
    private static Modules modules;

    private final VaultEconomy m_vaultEconomy = new VaultEconomy();
    private DatabaseManager m_databaseManager;

    /**
     * Announce the economy before the other plugins start, because they look for it only once.
     */
    @Override
    public void onLoad()
    {
        getServer().getServicesManager().register(Economy.class, m_vaultEconomy, this, ServicePriority.Highest);
    }

    @Override
    public void onEnable()
    {
        saveDefaultConfig();
        modules = Modules.start(this, m_vaultEconomy);
        m_databaseManager = new DatabaseManager(modules.database());
        startTrade();
    }

    private void startTrade()
    {
        ShopCommandManager shops = new ShopCommandManager(this);
        getCommand("shop").setExecutor(shops);
        getCommand("shop").setTabCompleter(shops);
        getCommand("workshop").setExecutor(new WorkshopManager(this));
        getCommand("workshop").setTabCompleter(new WorkshopManagerTabCompleter(this));
        PluginManager plugins = getServer().getPluginManager();
        plugins.registerEvents(new WorkshopManagerEvent(this), this);
        plugins.registerEvents(new ShopEventManager(this), this);
    }

    @Override
    public void onDisable()
    {
        if (modules != null)
        {
            modules.stop();
            modules = null;
        }
    }

    /**
     * Get the database, for the shops and the workshop.
     *
     * @return the access to the connections
     */
    public DatabaseManager getDatabaseManager()
    {
        return m_databaseManager;
    }

    /**
     * Get the texts, for the shops and the workshop.
     *
     * @return the texts
     */
    public static Messages getMessages()
    {
        return modules.messages();
    }

    /**
     * Get the money and the tokens, for the shops and the workshop.
     *
     * @return the module
     */
    public static EconomyModule getEconomy()
    {
        return modules.economy();
    }

    /**
     * Get the levels, the nations and the quests, for the shops and the workshop.
     *
     * @return the module
     */
    public static ProgressionModule getProgression()
    {
        return modules.progression();
    }
}
