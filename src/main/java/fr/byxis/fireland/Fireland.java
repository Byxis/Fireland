package fr.byxis.fireland;

import fr.byxis.fireland.economy.wallet.VaultEconomy;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * The plugin. It starts and stops the modules, and holds no rule of the game.
 */
public class Fireland extends JavaPlugin
{
    private final VaultEconomy m_vaultEconomy = new VaultEconomy();
    private Modules m_modules;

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
        m_modules = Modules.start(this, m_vaultEconomy);
    }

    @Override
    public void onDisable()
    {
        if (m_modules != null)
        {
            m_modules.stop();
            m_modules = null;
        }
    }
}
