package fr.byxis.fireland.hub.moderation;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.common.task.DatabaseWorker;
import fr.byxis.fireland.common.travel.Travels;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.hub.building.BuildMode;
import fr.byxis.fireland.hub.moderation.sheet.AwayChangeRepository;
import fr.byxis.fireland.hub.moderation.sheet.AwayChanges;
import fr.byxis.fireland.hub.moderation.sheet.AwayInventory;
import fr.byxis.fireland.hub.moderation.sheet.AwayListener;
import fr.byxis.fireland.hub.moderation.sheet.BackpackDesk;
import fr.byxis.fireland.hub.moderation.sheet.PlayerListMenu;
import fr.byxis.fireland.hub.moderation.sheet.PlayerReader;
import fr.byxis.fireland.hub.moderation.sheet.PlayerSheets;
import fr.byxis.fireland.hub.moderation.sheet.SheetText;
import fr.byxis.fireland.survival.SurvivalModule;
import java.nio.file.Path;
import java.time.InstantSource;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scoreboard.Scoreboard;

/**
 * The staff mode, with its menus. This is the only class of the package that the module has to know: it creates the others.
 */
public class ModerationPart
{
    private static final String WEAPONMECHANICS = "WeaponMechanics";
    private static final String NAME = "moderation";
    private static final String PLAYER_FILES = "playerdata";

    private final Plugin m_plugin;
    private final Messages m_messages;
    private final StaffMode m_mode;
    private final Watches m_watches;
    private final WatchBar m_bar;
    private final StaffNames m_names;
    private final DatabaseWorker m_worker;
    private final AwayChanges m_changes;
    private final PlayerSheets m_sheets;
    private final PlayerListMenu m_list;
    private final CommandProvider m_command;

    /**
     * Create the part.
     *
     * @param _plugin   the plugin that owns the listeners and the tasks
     * @param _database the database, with the tables of the module
     * @param _support  what the commands share
     * @param _travels  cancels a trip
     * @param _modules  what the game knows about the players
     * @param _building tells who builds, and ends this mode
     */
    public ModerationPart(Plugin _plugin, Database _database, CommandSupport _support, Travels _travels,
                          GameModules _modules, BuildMode _building)
    {
        this.m_plugin = _plugin;
        this.m_messages = _support.messages();
        PlayerReader reader = new PlayerReader(_modules);
        StaffTrace trace = new StaffTrace(_modules.facts(), reader::isFighting, _modules.items()::identify,
                InstantSource.system());
        Interruption interruption = new Interruption(List.of(_building::interrupt, _modules.survival()::interrupt,
                _travels::cancel),
                List.of(_modules.nests()::leaveGroup, _modules.bunkers()::exitOf));
        this.m_mode = new StaffMode(interruption,
                new ReturnPlaces(new WorldTerrain(), _modules.world()::respawnPointOf), new ReturnPoints(_plugin, "staff-mode"),
                new HiddenStaff(_plugin), trace, m_messages, _plugin.getLogger());
        this.m_watches = new Watches(m_mode, (viewer, target) -> target.getTrackedBy().contains(viewer), trace,
                m_messages);
        this.m_bar = new WatchBar(m_watches, reader::read, m_messages);
        this.m_names = new StaffNames(_plugin.getServer().getScoreboardManager().getNewScoreboard(), reader::read);

        Server server = _plugin.getServer();
        BukkitScheduler scheduler = server.getScheduler();
        Path files = server.getWorlds().getFirst().getWorldFolder().toPath().resolve(PLAYER_FILES);
        AwayInventory away = new AwayInventory(files, ItemStack::deserializeBytes,
                task -> scheduler.runTaskAsynchronously(_plugin, task), task -> scheduler.runTask(_plugin, task),
                _plugin.getLogger());
        this.m_worker = new DatabaseWorker(NAME, _plugin.getLogger());
        this.m_changes = new AwayChanges(new AwayChangeRepository(_database), m_worker.background(), _plugin.getLogger());
        SheetText text = new SheetText(m_messages);
        this.m_sheets = new PlayerSheets(reader::read, _building::isInside, away, m_changes, text, m_watches::start,
                deskOf(_modules.survival()), trace);
        this.m_list = new PlayerListMenu(reader::read, reader::isFighting, m_sheets, text, m_watches::start, m_mode::leave);
        this.m_command = new ModCommand(_support, m_mode, m_watches, m_list);
    }

    private static BackpackDesk deskOf(SurvivalModule _survival)
    {
        return new BackpackDesk()
        {
            @Override
            public void inspect(Player _moderator, Collection<ItemStack> _items)
            {
                _survival.inspectBackpack(_moderator, _items);
            }

            @Override
            public void close(Player _player, ItemStack _backpack)
            {
                _survival.closeBackpack(_player, _backpack);
            }
        };
    }

    /**
     * Read what waits for the players, then start the listeners and the tasks. Call it before the first player
     * joins, because the mode of a moderator who left ends at their next connection.
     */
    public void start()
    {
        PluginManager plugins = m_plugin.getServer().getPluginManager();
        BukkitScheduler scheduler = m_plugin.getServer().getScheduler();
        m_changes.load();
        plugins.registerEvents(new AwayListener(m_changes, m_sheets), m_plugin);
        plugins.registerEvents(new StaffModeListener(m_mode, m_messages), m_plugin);
        plugins.registerEvents(new WatchListener(m_mode, m_watches, (moderator, target) -> scheduler.runTask(m_plugin,
                () -> m_list.openSheet(moderator, new KnownPlayer(target.getUniqueId(), target.getName())))), m_plugin);
        if (plugins.isPluginEnabled(WEAPONMECHANICS))
        {
            plugins.registerEvents(new StaffWeaponListener(m_mode), m_plugin);
        }
        scheduler.runTaskTimer(m_plugin, m_worker::runAnswers, 1, 1);
        scheduler.runTaskTimer(m_plugin, m_mode::run, StaffMode.PERIOD_TICKS, StaffMode.PERIOD_TICKS);
        scheduler.runTaskTimer(m_plugin, m_watches::run, Watches.PERIOD_TICKS, Watches.PERIOD_TICKS);
        scheduler.runTaskTimer(m_plugin, () -> m_bar.run(m_mode.moderators()), WatchBar.PERIOD_TICKS, WatchBar.PERIOD_TICKS);
        scheduler.runTaskTimer(m_plugin, this::writeNames, StaffNames.PERIOD_TICKS, StaffNames.PERIOD_TICKS);
        scheduler.runTaskTimer(m_plugin, m_sheets::run, PlayerSheets.PERIOD_TICKS, PlayerSheets.PERIOD_TICKS);
    }

    private void writeNames()
    {
        if (m_mode.count() > 0)
        {
            m_names.run(m_plugin.getServer().getOnlinePlayers());
        }
    }

    /**
     * Tell if a player is in the staff mode.
     *
     * @param _player the player
     * @return whether they watch the game
     */
    public boolean isInside(Player _player)
    {
        return m_mode.isInside(_player.getUniqueId());
    }

    /**
     * Get the names that a moderator in the mode sees above the heads.
     *
     * @param _reader any player
     * @return a board with the teams to show them, or empty outside the mode
     */
    public Optional<Scoreboard> namesFor(Player _reader)
    {
        return m_mode.isInside(_reader.getUniqueId()) ? Optional.of(m_names.board()) : Optional.empty();
    }

    /**
     * Save what waits for the players. Call it when the plugin stops, before the database closes.
     */
    public void stop()
    {
        m_sheets.clearCursors();
        m_mode.quitAll();
        m_changes.save();
        m_worker.close();
    }

    /**
     * Get the command of the staff mode.
     *
     * @return the command, to register
     */
    public CommandProvider command()
    {
        return m_command;
    }
}
