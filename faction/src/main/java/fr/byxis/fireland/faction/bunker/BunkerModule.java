package fr.byxis.fireland.faction.bunker;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuCard;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuModel;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.permission.PermissionNode;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.economy.EconomyModule;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.FactionColor;
import fr.byxis.fireland.faction.FactionModule;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.bunker.command.BunkerCommand;
import fr.byxis.fireland.faction.bunker.listener.BunkerBlocks;
import fr.byxis.fireland.faction.bunker.listener.BunkerListener;
import fr.byxis.fireland.faction.bunker.menu.BunkerMenu;
import fr.byxis.fireland.faction.bunker.menu.ChestMenu;
import fr.byxis.fireland.faction.bunker.menu.MachineMenu;
import fr.byxis.fireland.faction.bunker.menu.SkinMenu;
import fr.byxis.fireland.faction.menu.ConfirmationDialog;
import fr.byxis.fireland.items.ItemCatalog;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/**
 * The bunkers of the factions. This is the only class that the plugin has to know to start them, after the factions.
 */
public class BunkerModule
{
    private static final int MENU_SLOT = 22;
    private static final MenuCard MENU_CARD = new MenuCard(18, 3, 2);
    private static final int TICKS = 20;
    /** A tick lasts 50 ms, so most of it stays for the game. */
    private static final Duration BUILD_TIME = Duration.ofMillis(10);

    private final Plugin m_plugin;
    private final BunkerRules m_rules;
    private final BuildQueue m_queue;
    private final Visits m_visits;
    private final BunkerChests m_chests;
    private final BunkerSaver m_saver;
    private final BunkerActions m_actions;
    private final Messages m_messages;
    private final List<Listener> m_listeners;
    private final CommandProvider m_command;

    /**
     * Read the file and create the module.
     *
     * @param _plugin   the plugin that owns the listeners and the tasks
     * @param _database the database, with the tables of {@link fr.byxis.fireland.faction.FactionSchema}
     * @param _module   the factions
     * @param _economy  the tokens
     * @param _items    creates what the machines make
     * @param _access   what the rest of the game knows about a player who wants to enter
     * @throws IllegalStateException if the file has a mistake
     */
    public BunkerModule(Plugin _plugin, Database _database, FactionModule _module, EconomyModule _economy,
            ItemCatalog _items, BunkerAccess _access)
    {
        this.m_plugin = _plugin;
        this.m_rules = BunkerRules.load(_plugin.getDataPath(), _plugin.getClass().getClassLoader(), _module.rules(),
                _items::contains);
        Factions factions = _module.factions();
        FactionTexts texts = _module.texts();
        this.m_messages = texts.messages();
        EventPublisher events = _plugin.getServer().getPluginManager()::callEvent;
        Bunkers bunkers = new Bunkers(m_rules, Clock.systemUTC());
        this.m_queue = new BuildQueue(BUILD_TIME, System::nanoTime);
        BunkerSites sites = new BunkerSites(new SchematicBuilder(_plugin, m_rules.world(), m_queue,
                faction -> factions.find(faction).map(Faction::color).orElse(FactionColor.GRAY).dye()));
        this.m_chests = new BunkerChests(_plugin.getLogger());
        this.m_visits = new Visits(factions, bunkers, m_rules, sites, _access, texts);
        BunkerWorks works = new BunkerWorks(bunkers, sites, m_visits, this::runLater);
        BunkerUpgrades upgrades = new BunkerUpgrades(factions, bunkers, m_rules, sites, works, _module.treasury(),
                _economy.cashier(), _economy.tokens(), events);
        BunkerSkins skins = new BunkerSkins(bunkers, m_rules, sites, works, m_visits);
        BunkerMachines machines = new BunkerMachines(bunkers, m_visits, _items);
        this.m_actions = new BunkerActions(factions, bunkers, m_rules, m_visits, works, upgrades, skins, machines, m_chests, texts,
                new ConfirmationDialog(m_messages));
        this.m_saver = new BunkerSaver(new BunkerRepository(_database), bunkers, m_chests, m_visits,
                _module.background(), _plugin.getLogger());
        SkinMenu skinMenu = new SkinMenu(bunkers, m_rules, sites, skins, m_visits, m_actions, m_messages);
        this.m_listeners = List.of(
                new BunkerListener(m_visits, new BunkerDisbander(bunkers, sites, m_chests, m_visits), m_saver, texts),
                new BunkerBlocks(m_visits,
                        new BunkerMenu(factions, bunkers, m_rules, m_visits, m_actions, machines, skinMenu, texts),
                        new MachineMenu(m_rules, machines, m_visits, m_actions, _items, m_messages),
                        new ChestMenu(m_rules, m_visits, m_actions, m_messages)));
        this.m_command = new BunkerCommand(_module.support(), factions, bunkers, m_visits, m_actions);
        _module.menu().addButton(MENU_SLOT, MENU_CARD, this::button);
    }

    /**
     * Read the bunkers and start to listen to the game. It blocks, so call it when the server starts, after the factions.
     */
    public void start()
    {
        m_saver.load();
        m_listeners.forEach(listener -> m_plugin.getServer().getPluginManager().registerEvents(listener, m_plugin));
        m_plugin.getServer().getScheduler().runTaskTimer(m_plugin, m_queue::run, 1, 1);
    }

    /**
     * Close the chests and save the bunkers. Call it when the server stops, before the factions stop.
     */
    public void stop()
    {
        m_chests.closeAll();
        m_saver.saveAll();
    }

    /**
     * Find where the exit of a bunker leads.
     *
     * @param _player the player
     * @return the place, or empty if the player is not in a bunker
     */
    public Optional<Location> exitOf(Player _player)
    {
        return m_visits.exitOf(_player);
    }

    /**
     * Get the permissions, with the ones of the looks that the file lists.
     *
     * @return the permissions, to register
     */
    public List<PermissionNode> permissions()
    {
        List<PermissionNode> permissions = new ArrayList<>(List.of(BunkerPermission.values()));
        permissions.addAll(m_rules.skins());
        return permissions;
    }

    /**
     * Get the commands of the module.
     *
     * @return the commands, to register
     */
    public List<CommandProvider> commands()
    {
        return List.of(m_command);
    }

    private MenuButton button(Player _player, Faction _faction)
    {
        if (_faction.level() < m_rules.factionLevel())
        {
            return MenuButton.decoration(MenuIcon.of(Material.STONE, m_messages.text(_player, BunkerMessage.BUTTON),
                    m_messages.text(_player, BunkerMessage.BUTTON_LOCKED, number("level", m_rules.factionLevel()))),
                    MenuModel.LOCK);
        }
        return new MenuButton(MenuIcon.of(Material.STONE, m_messages.text(_player, BunkerMessage.BUTTON)), click ->
        {
            click.player().closeInventory();
            m_actions.enter(click.player());
        });
    }

    private void runLater(Duration _delay, Runnable _action)
    {
        m_plugin.getServer().getScheduler().runTaskLater(m_plugin, _action, _delay.toSeconds() * TICKS);
    }
}
