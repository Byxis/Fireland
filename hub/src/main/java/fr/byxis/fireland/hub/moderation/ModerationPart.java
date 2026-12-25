package fr.byxis.fireland.hub.moderation;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.common.travel.Travels;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.hub.moderation.sheet.AwayInventory;
import fr.byxis.fireland.hub.moderation.sheet.PlayerListMenu;
import fr.byxis.fireland.hub.moderation.sheet.PlayerReader;
import fr.byxis.fireland.hub.moderation.sheet.PlayerSheets;
import fr.byxis.fireland.hub.moderation.sheet.SheetText;
import java.nio.file.Path;
import java.util.List;
import org.bukkit.Server;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scheduler.BukkitScheduler;

/**
 * The staff mode, with its menus. This is the only class of the package that the module has to know: it creates the others.
 */
public class ModerationPart
{
    private static final String WEAPONMECHANICS = "WeaponMechanics";
    private static final String PLAYER_FILES = "playerdata";

    private final Plugin m_plugin;
    private final Messages m_messages;
    private final StaffMode m_mode;
    private final Watches m_watches;
    private final PlayerSheets m_sheets;
    private final PlayerListMenu m_list;
    private final CommandProvider m_command;

    /**
     * Create the part.
     *
     * @param _plugin  the plugin that owns the listeners and the tasks
     * @param _support what the commands share
     * @param _travels cancels a trip
     * @param _modules what the game knows about the players
     */
    public ModerationPart(Plugin _plugin, CommandSupport _support, Travels _travels, GameModules _modules)
    {
        this.m_plugin = _plugin;
        this.m_messages = _support.messages();
        Interruption interruption = new Interruption(List.of(_modules.survival()::interrupt, _travels::cancel),
                List.of(_modules.nests()::leaveGroup, _modules.bunkers()::exitOf));
        this.m_mode = new StaffMode(interruption,
                new ReturnPlaces(new WorldTerrain(), _modules.world()::respawnPointOf), new ReturnPoints(_plugin),
                new HiddenStaff(_plugin), m_messages, _plugin.getLogger());
        this.m_watches = new Watches(m_mode, (viewer, target) -> target.getTrackedBy().contains(viewer), m_messages);

        Server server = _plugin.getServer();
        BukkitScheduler scheduler = server.getScheduler();
        Path files = server.getWorlds().getFirst().getWorldFolder().toPath().resolve(PLAYER_FILES);
        AwayInventory away = new AwayInventory(files, ItemStack::deserializeBytes,
                task -> scheduler.runTaskAsynchronously(_plugin, task), task -> scheduler.runTask(_plugin, task), _plugin.getLogger());
        SheetText text = new SheetText(m_messages);
        PlayerReader reader = new PlayerReader(_modules);
        this.m_sheets = new PlayerSheets(reader::read, away, text, m_watches::start,
                _modules.survival()::inspectBackpack);
        this.m_list = new PlayerListMenu(reader::read, reader::isFighting, m_sheets, text, m_watches::start, m_mode::leave);
        this.m_command = new ModCommand(_support, m_mode, m_watches, m_list);
    }

    /**
     * Start the listeners and the tasks. Call it before the first player joins, because the mode of a moderator who left ends at
     * their next connection.
     */
    public void start()
    {
        PluginManager plugins = m_plugin.getServer().getPluginManager();
        BukkitScheduler scheduler = m_plugin.getServer().getScheduler();
        plugins.registerEvents(new StaffModeListener(m_mode, m_messages), m_plugin);
        plugins.registerEvents(new WatchListener(m_mode, m_watches, (moderator, target) -> scheduler.runTask(m_plugin,
                () -> m_list.openSheet(moderator, new KnownPlayer(target.getUniqueId(), target.getName())))), m_plugin);
        if (plugins.isPluginEnabled(WEAPONMECHANICS))
        {
            plugins.registerEvents(new StaffWeaponListener(m_mode), m_plugin);
        }
        scheduler.runTaskTimer(m_plugin, m_mode::run, StaffMode.PERIOD_TICKS, StaffMode.PERIOD_TICKS);
        scheduler.runTaskTimer(m_plugin, m_watches::run, Watches.PERIOD_TICKS, Watches.PERIOD_TICKS);
        scheduler.runTaskTimer(m_plugin, m_sheets::run, PlayerSheets.PERIOD_TICKS, PlayerSheets.PERIOD_TICKS);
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
