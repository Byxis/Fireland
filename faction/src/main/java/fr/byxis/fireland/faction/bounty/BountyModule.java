package fr.byxis.fireland.faction.bounty;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.economy.wallet.Wallet;
import fr.byxis.fireland.faction.FactionModule;
import java.time.Clock;
import org.bukkit.plugin.Plugin;

/**
 * The bounties. This is the only class that the plugin has to know to start them, after the factions.
 */
public class BountyModule
{
    private final Plugin m_plugin;
    private final FactionModule m_module;
    private final Bounties m_bounties;
    private final BountyMenu m_menu;

    /**
     * Create the bounties.
     *
     * @param _plugin   the plugin that owns the listener
     * @param _database the database, with the tables of the faction module
     * @param _factions the factions
     * @param _wallet   the pocket money
     */
    public BountyModule(Plugin _plugin, Database _database, FactionModule _factions, Wallet _wallet)
    {
        this.m_plugin = _plugin;
        this.m_module = _factions;
        this.m_bounties = new Bounties(new BountyRepository(_database), _factions.background(), _factions.factions(),
                _factions.rules(), _wallet, _plugin.getServer().getPluginManager()::callEvent, Clock.systemUTC(),
                _plugin.getLogger());
        this.m_menu = new BountyMenu(m_bounties, _wallet, _factions.texts());
    }

    /**
     * Read the bounties and start to listen to the deaths. It blocks, so call it when the server starts.
     */
    public void start()
    {
        m_bounties.load();
        m_plugin.getServer().getPluginManager().registerEvents(
                new BountyListener(m_bounties, m_module.texts().messages()), m_plugin);
    }

    /**
     * Save the bounties. Call it when the server stops, before the factions stop.
     */
    public void stop()
    {
        m_bounties.save();
    }

    /**
     * Get the bounties, for the sidebar.
     *
     * @return the bounties
     */
    public Bounties bounties()
    {
        return m_bounties;
    }

    /**
     * Get the menu, for the hub.
     *
     * @return the menu
     */
    public BountyMenu menu()
    {
        return m_menu;
    }
}
