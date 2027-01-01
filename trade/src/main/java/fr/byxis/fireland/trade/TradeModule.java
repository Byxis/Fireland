package fr.byxis.fireland.trade;

import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.common.task.DatabaseWorker;
import fr.byxis.fireland.common.time.PlayerTime;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.economy.EconomyModule;
import fr.byxis.fireland.economy.token.Purchase;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.trade.recycling.Recycler;
import fr.byxis.fireland.trade.recycling.RecyclingFile;
import fr.byxis.fireland.trade.recycling.RecyclingMenu;
import fr.byxis.fireland.trade.shop.Grants;
import fr.byxis.fireland.trade.shop.PermissionArticle;
import fr.byxis.fireland.trade.shop.Shop;
import fr.byxis.fireland.trade.shop.ShopCommand;
import fr.byxis.fireland.trade.shop.ShopFile;
import fr.byxis.fireland.trade.shop.ShopMenu;
import fr.byxis.fireland.trade.shop.Shops;
import fr.byxis.fireland.trade.skin.RotationDate;
import fr.byxis.fireland.trade.skin.Skin;
import fr.byxis.fireland.trade.skin.SkinCommand;
import fr.byxis.fireland.trade.skin.SkinMenu;
import fr.byxis.fireland.trade.skin.SkinRepository;
import fr.byxis.fireland.trade.skin.SkinRotation;
import fr.byxis.fireland.trade.workshop.BreakRisk;
import fr.byxis.fireland.trade.workshop.CraftAnnouncer;
import fr.byxis.fireland.trade.workshop.RecipeFile;
import fr.byxis.fireland.trade.workshop.Workbench;
import fr.byxis.fireland.trade.workshop.WorkbenchRepository;
import fr.byxis.fireland.trade.workshop.Workbenches;
import fr.byxis.fireland.trade.workshop.Workshop;
import fr.byxis.fireland.trade.workshop.WorkshopCommand;
import fr.byxis.fireland.trade.workshop.WorkshopMenu;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.InstantSource;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitScheduler;

/**
 * The trade with the players: the shops, the skins on sale, the workshop and the recycling. This is the only class that the
 * plugin has to know: it creates the others.
 */
public class TradeModule
{
    private static final long ROTATION_PERIOD_TICKS = 200;
    private static final long ANNOUNCEMENT_PERIOD_TICKS = 20;
    private static final int BREAK_PERCENTAGE = 10;
    private static final String SKIN_SHOP = "skin";

    private final Plugin m_plugin;
    private final Logger m_logger;
    private final DatabaseWorker m_worker;
    private final InstantSource m_clock = InstantSource.system();
    private final SkinRepository m_skins;
    private final Shops m_shops;
    private final RecyclingMenu m_recycling;
    private final Workshop m_workshop;
    private final CraftAnnouncer m_announcer;
    private final List<CommandProvider> m_commands;

    /**
     * Create the module. It reads its files from the folder of the plugin, and writes the ones that are missing.
     *
     * @param _plugin   the plugin that owns the tasks and the files
     * @param _database the database, with the tables of {@link TradeSchema}
     * @param _messages the texts
     * @param _players  every known player
     * @param _sessions the data of the connected players
     * @param _catalog  every item by its identifier
     * @param _economy  the money and the tokens
     * @param _links    what the other modules give
     */
    public TradeModule(Plugin _plugin, Database _database, Messages _messages, PlayerDirectory _players, Sessions _sessions,
            ItemCatalog _catalog, EconomyModule _economy, TradeLinks _links)
    {
        this.m_plugin = _plugin;
        this.m_logger = _plugin.getLogger();
        this.m_worker = new DatabaseWorker("trade", m_logger);
        EventPublisher events = _plugin.getServer().getPluginManager()::callEvent;
        Path folder = _plugin.getDataFolder().toPath();
        ClassLoader resources = getClass().getClassLoader();
        Map<String, Shop> shops = ShopFile.load(folder, resources);
        this.m_skins = new SkinRepository(_database, skinsOf(shops));
        this.m_shops = new Shops(shops, _catalog, _economy.wallet(), _links.customers(), grants(_economy, _links), events);
        RandomGenerator random = new SecureRandom();
        TokenPayment tokens = (player, purchase, deliver) -> _economy.cashier().charge(player, purchase, invoice -> deliver.run());
        this.m_workshop = new Workshop(RecipeFile.load(folder, resources), _catalog,
                workbenches(_sessions.add(new WorkbenchRepository(_database))), new BreakRisk(BREAK_PERCENTAGE, random), m_clock,
                tokens, events);
        this.m_recycling = new RecyclingMenu(new Recycler(RecyclingFile.load(folder, resources), _catalog, random, events),
                _messages, task -> _plugin.getServer().getScheduler().runTask(_plugin, task));
        WorkshopMenu workshopMenu = new WorkshopMenu(m_workshop, _catalog, m_clock, _messages, m_recycling::open);
        this.m_announcer = new CraftAnnouncer(m_workshop, workshopMenu, _messages, m_clock);
        SkinMenu skinMenu = new SkinMenu(m_skins, m_worker.background(), _messages,
                new RotationDate(m_clock, PlayerTime.ZONE), PlayerTime.ZONE, this::putOnSale);
        CommandSupport support = new CommandSupport(_messages, _players);
        this.m_commands = List.of(new SkinCommand(support, skinMenu),
                new ShopCommand(support, m_shops, new ShopMenu(m_shops, _messages)),
                new WorkshopCommand(support, m_workshop, workshopMenu));
    }

    /**
     * Start the tasks and the listeners. A rotation whose date passed while the server was off starts now.
     */
    public void start()
    {
        m_plugin.getServer().getPluginManager().registerEvents(m_recycling, m_plugin);
        BukkitScheduler scheduler = m_plugin.getServer().getScheduler();
        scheduler.runTaskTimer(m_plugin, m_worker::runAnswers, 1, 1);
        scheduler.runTaskTimer(m_plugin, () -> m_announcer.run(m_plugin.getServer().getOnlinePlayers()),
                ANNOUNCEMENT_PERIOD_TICKS, ANNOUNCEMENT_PERIOD_TICKS);
        scheduler.runTaskTimer(m_plugin, this::refreshSkins, 1, ROTATION_PERIOD_TICKS);
    }

    /**
     * Count the items of the workshop that a player can take.
     *
     * @param _player the player
     * @return how many items are ready
     */
    public int readyCrafts(Player _player)
    {
        return m_workshop.countReady(_player);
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

    private static List<PermissionArticle> skinsOf(Map<String, Shop> _shops)
    {
        return Optional.ofNullable(_shops.get(SKIN_SHOP)).map(Shop::articles).orElse(List.of()).stream()
                .filter(PermissionArticle.class::isInstance)
                .map(PermissionArticle.class::cast)
                .toList();
    }

    private static Grants grants(EconomyModule _economy, TradeLinks _links)
    {
        return new Grants()
        {
            @Override
            public boolean owns(Player _player, String _permission)
            {
                return _player.isPermissionSet(_permission) && _player.hasPermission(_permission);
            }

            @Override
            public void grant(Player _player, String _permission)
            {
                _links.give().accept(_player, _permission);
            }

            @Override
            public void sell(Player _player, Purchase _purchase, String _permission, Runnable _onGiven)
            {
                _economy.unlocks().sell(_player, _purchase, _permission, _onGiven);
            }
        };
    }

    private static Workbenches workbenches(SessionStore<Workbench> _store)
    {
        return new Workbenches()
        {
            @Override
            public Optional<Workbench> find(UUID _player)
            {
                return _store.find(_player);
            }

            @Override
            public Workbench update(UUID _player, UnaryOperator<Workbench> _change)
            {
                return _store.update(_player, _change);
            }
        };
    }

    private void refreshSkins()
    {
        m_worker.background().run(() ->
        {
            OptionalInt started = m_skins.startIfDue(m_clock.instant());
            return new Refresh(started, m_skins.find());
        }, refresh ->
        {
            log(refresh.started());
            putOnSale(refresh.rotation());
        }, () ->
        {
        });
    }

    private void putOnSale(SkinRotation _rotation)
    {
        m_shops.putOnSale(_rotation.skins().stream().filter(Skin::isOnSale).map(Skin::permission)
                .collect(Collectors.toUnmodifiableSet()));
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

    private record Refresh(OptionalInt started, SkinRotation rotation)
    {
    }
}
