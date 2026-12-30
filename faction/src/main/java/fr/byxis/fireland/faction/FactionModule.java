package fr.byxis.fireland.faction;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.common.task.Background;
import fr.byxis.fireland.common.task.DatabaseWorker;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.economy.wallet.Wallet;
import fr.byxis.fireland.faction.command.FactionCommand;
import fr.byxis.fireland.faction.listener.FactionAnnouncer;
import fr.byxis.fireland.faction.listener.FactionChatListener;
import fr.byxis.fireland.faction.listener.FactionChatShortcut;
import fr.byxis.fireland.faction.listener.FactionSaveListener;
import fr.byxis.fireland.faction.listener.FactionSkins;
import fr.byxis.fireland.faction.listener.NameTags;
import fr.byxis.fireland.faction.menu.ConfirmationDialog;
import fr.byxis.fireland.faction.menu.FactionMenu;
import fr.byxis.fireland.progression.level.Levels;
import java.time.Clock;
import java.util.List;
import java.util.logging.Level;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

/**
 * The factions, their members, their treasury and their perks. This is the only class that the plugin has to know to start
 * them.
 */
public class FactionModule
{
    private final Plugin m_plugin;
    private final DatabaseWorker m_worker;
    private final Factions m_factions;
    private final Treasury m_treasury;
    private final FactionTexts m_texts;
    private final FactionRules m_rules;
    private final CommandSupport m_support;
    private final FactionMenu m_menu;
    private final FactionActions m_actions;
    private final List<CommandProvider> m_commands;

    /**
     * Read the file and create the module.
     *
     * @param _plugin   the plugin that owns the listeners and the tasks
     * @param _database the database, with the tables of {@link FactionSchema}
     * @param _messages the texts
     * @param _players  every known player
     * @param _wallet   the pocket money
     * @param _levels   the levels of the players
     * @throws IllegalStateException if the file has a mistake
     */
    public FactionModule(Plugin _plugin, Database _database, Messages _messages, PlayerDirectory _players,
            Wallet _wallet, Levels _levels)
    {
        this.m_plugin = _plugin;
        this.m_worker = new DatabaseWorker("faction", _plugin.getLogger());
        EventPublisher events = _plugin.getServer().getPluginManager()::callEvent;
        this.m_rules = FactionRules.load(_plugin.getDataPath(), _plugin.getClass().getClassLoader());
        this.m_factions = new Factions(new FactionRepository(_database), m_worker.background(), _plugin.getLogger());
        Memberships memberships = new Memberships(m_factions, m_rules, _wallet, _levels::levelOf, events,
                Clock.systemUTC());
        this.m_treasury = new Treasury(m_factions, m_rules, _wallet, events);
        this.m_texts = new FactionTexts(_messages, _players);
        this.m_actions = new FactionActions(m_factions, memberships, m_treasury, m_rules, m_texts,
                new ConfirmationDialog(_messages));
        this.m_menu = new FactionMenu(m_factions, m_rules, m_actions, m_texts);
        this.m_support = new CommandSupport(_messages, _players);
        this.m_commands = List.of(new FactionCommand(m_support, m_factions, memberships, m_treasury, m_rules,
                m_actions, m_menu, m_texts));
    }

    /**
     * Read the factions and start to listen to the game. It blocks, so call it when the server starts.
     */
    public void start()
    {
        m_factions.load();
        NameTags names = new NameTags(m_factions, m_plugin.getServer().getScoreboardManager().getMainScoreboard());
        names.clear();
        register(new FactionSaveListener(m_factions), new FactionAnnouncer(m_factions, m_texts),
                new FactionChatListener(m_factions),
                new FactionChatShortcut(m_actions, task -> m_plugin.getServer().getScheduler().runTask(m_plugin, task)),
                new FactionSkins(m_plugin, m_factions, m_rules.skinPermission()), names);
        m_plugin.getServer().getScheduler().runTaskTimer(m_plugin, m_worker::runAnswers, 1, 1);
    }

    /**
     * Save the factions. Call it when the server stops, before the database closes.
     */
    public void stop()
    {
        m_factions.saveAll();
        m_worker.close();
        if (m_factions.countUnsaved() > 0)
        {
            m_plugin.getLogger().log(Level.SEVERE, "The last changes of {0} factions are lost",
                    m_factions.countUnsaved());
        }
    }

    /**
     * Get the factions.
     *
     * @return the factions
     */
    public Factions factions()
    {
        return m_factions;
    }

    /**
     * Get the money of the factions.
     *
     * @return the treasury
     */
    public Treasury treasury()
    {
        return m_treasury;
    }

    /**
     * Get the prices and the limits, for the other parts of the factions.
     *
     * @return the rules
     */
    public FactionRules rules()
    {
        return m_rules;
    }

    /**
     * Get the texts, for the other parts of the factions.
     *
     * @return the texts
     */
    public FactionTexts texts()
    {
        return m_texts;
    }

    /**
     * Get what the commands need, for the other parts of the factions.
     *
     * @return the support of the commands
     */
    public CommandSupport support()
    {
        return m_support;
    }

    /**
     * Get what uses the database, so the other parts of the factions are saved in the same order.
     *
     * @return the runner of the tasks
     */
    public Background background()
    {
        return m_worker.background();
    }

    /**
     * Get the menu of a faction, for the intendant.
     *
     * @return the menu
     */
    public FactionMenu menu()
    {
        return m_menu;
    }

    /**
     * Get the commands of the module.
     *
     * @return the commands, to register
     */
    public List<CommandProvider> commands()
    {
        return m_commands;
    }

    private void register(Listener... _listeners)
    {
        PluginManager plugins = m_plugin.getServer().getPluginManager();
        for (Listener listener : _listeners)
        {
            plugins.registerEvents(listener, m_plugin);
        }
    }
}
