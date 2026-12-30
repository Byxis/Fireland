package fr.byxis.fireland.faction.zone;

import fr.byxis.fireland.common.travel.Travels;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.core.menu.MenuCard;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.economy.token.Tokens;
import fr.byxis.fireland.economy.wallet.Wallet;
import fr.byxis.fireland.faction.FactionModule;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.progression.level.Levels;
import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * The capture zones. This is the only class that the plugin has to know to start them, after the factions.
 */
public class ZoneModule
{
    private static final int BUTTON_SLOT = 32;
    private static final MenuCard BUTTON_CARD = new MenuCard(21, 3, 2);
    private static final long TICKS_PER_SECOND = 20;

    private final Plugin m_plugin;
    private final FactionModule m_module;
    private final ZoneFile m_file;
    private final Zones m_zones;
    private final ZoneTask m_task;
    private final ZoneMenu m_menu;

    /**
     * Read the file and create the zones.
     *
     * @param _plugin   the plugin that owns the listener and the task
     * @param _database the database, with the tables of the faction module
     * @param _factions the factions
     * @param _tokens   gives the tokens at the end of an ownership
     * @param _wallet   pays the teleports
     * @param _levels   the levels of the players
     * @param _travels  the players who wait to leave
     * @param _isFree   tells whether a player can leave: not in combat and not infected
     * @throws IllegalStateException if the file has a mistake
     */
    public ZoneModule(Plugin _plugin, Database _database, FactionModule _factions, Tokens _tokens, Wallet _wallet,
            Levels _levels, Travels _travels, Predicate<Player> _isFree)
    {
        this.m_plugin = _plugin;
        this.m_module = _factions;
        this.m_file = ZoneFile.load(_plugin.getDataPath(), _plugin.getClass().getClassLoader());
        Factions factions = _factions.factions();
        Messages messages = _factions.texts().messages();
        Clock clock = Clock.systemUTC();
        EventPublisher events = _plugin.getServer().getPluginManager()::callEvent;
        this.m_zones = new Zones(new ZoneRepository(_database), _factions.background(), factions, events,
                _plugin.getLogger());
        ZoneSettings settings = m_file.settings();
        this.m_task = new ZoneTask(m_file, m_zones, factions,
                new ZoneGains(m_zones, factions, _factions.treasury(), _tokens, _factions.texts()),
                new ZoneRadar(factions, _levels::levelOf, settings),
                List.of(new ZoneBars(messages), new ZoneEntrances(messages, settings.playerLevel(), clock),
                        new CaptureNews(messages), new ZoneFlag()),
                _levels::addExperience, clock);
        this.m_menu = new ZoneMenu(m_file, m_zones, factions,
                new ZoneTravel(m_file, m_zones, factions, _wallet, _travels, _isFree, messages, clock), messages, clock);
    }

    /**
     * Read who holds the zones and start the captures. It blocks, so call it when the server starts, after the factions.
     */
    public void start()
    {
        m_zones.load(m_file);
        m_module.menu().addButton(BUTTON_SLOT, BUTTON_CARD,
                (player, faction) -> m_menu.button(player, click -> m_module.menu().open(click.player())));
        m_plugin.getServer().getPluginManager().registerEvents(new ZoneListener(m_file, m_zones, m_module.factions(),
                m_module.menu(), m_module.texts().messages()), m_plugin);
        m_plugin.getServer().getScheduler().runTaskTimer(m_plugin, m_task, TICKS_PER_SECOND, TICKS_PER_SECOND);
    }

    /**
     * Save the zones. Call it when the server stops, before the factions stop.
     */
    public void stop()
    {
        m_zones.save();
    }

    /**
     * Get the zones of the file.
     *
     * @return the zones
     */
    public Collection<Zone> zones()
    {
        return m_file.all();
    }

    /**
     * Get the blocks that change of color with the owner of a zone. It loads their chunks, so call it on the main thread.
     *
     * @param _zone the zone
     * @return the blocks, or nothing if the zone has no mast or if its world is not loaded
     */
    public Set<Block> mastOf(Zone _zone)
    {
        return ZoneFlag.blocksOf(_zone);
    }

    /**
     * Get the commands of the zones.
     *
     * @return the commands, to register
     */
    public List<CommandProvider> commands()
    {
        return List.of(new ZoneCommand(m_module.support(), m_file, m_zones));
    }
}
