package fr.byxis.fireland.trade;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.common.task.DatabaseWorker;
import fr.byxis.fireland.common.time.PlayerTime;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.trade.skin.RotationDate;
import fr.byxis.fireland.trade.skin.SkinCommand;
import fr.byxis.fireland.trade.skin.SkinMenu;
import fr.byxis.fireland.trade.skin.SkinRepository;
import java.time.InstantSource;
import java.util.List;
import java.util.OptionalInt;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitScheduler;

/**
 * The trade with the players. This is the only class that the plugin has to know: it creates the others. For now it holds
 * the rotation of the skins. The shops, the workshop and the recycling follow.
 */
public class TradeModule
{
    private static final long ROTATION_PERIOD_TICKS = 200;

    private final Plugin m_plugin;
    private final Logger m_logger;
    private final DatabaseWorker m_worker;
    private final InstantSource m_clock = InstantSource.system();
    private final SkinRepository m_skins;
    private final List<CommandProvider> m_commands;

    /**
     * Create the module.
     *
     * @param _plugin   the plugin that owns the tasks
     * @param _database the database, with the tables of {@link TradeSchema} and the old tables of the shops
     * @param _messages the texts
     * @param _players  every known player
     */
    public TradeModule(Plugin _plugin, Database _database, Messages _messages, PlayerDirectory _players)
    {
        this.m_plugin = _plugin;
        this.m_logger = _plugin.getLogger();
        this.m_worker = new DatabaseWorker("trade", m_logger);
        this.m_skins = new SkinRepository(_database);
        SkinMenu menu = new SkinMenu(m_skins, m_worker.background(), _messages, new RotationDate(m_clock, PlayerTime.ZONE),
                PlayerTime.ZONE);
        this.m_commands = List.of(new SkinCommand(new CommandSupport(_messages, _players), menu));
    }

    /**
     * Start the tasks. A rotation whose date passed while the server was off starts now.
     */
    public void start()
    {
        BukkitScheduler scheduler = m_plugin.getServer().getScheduler();
        scheduler.runTaskTimer(m_plugin, m_worker::runAnswers, 1, 1);
        scheduler.runTaskTimer(m_plugin, this::startRotationIfDue, 1, ROTATION_PERIOD_TICKS);
    }

    /**
     * Finish what uses the database. Call it when the server stops, before the database closes.
     */
    public void stop()
    {
        m_worker.close();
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

    private void startRotationIfDue()
    {
        m_worker.background().run(() -> m_skins.startIfDue(m_clock.instant()), this::log, () ->
        {
        });
    }

    private void log(OptionalInt _count)
    {
        _count.ifPresent(count ->
        {
            if (count > 0)
            {
                m_logger.log(Level.INFO, "The shop of the skins changed, {0} skins are on sale", count);
            }
            else
            {
                m_logger.warning("The next rotation of the skins had no skin left, so the shop did not change");
            }
        });
    }
}
