package fr.byxis.fireland.economy;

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
import fr.byxis.fireland.economy.bank.Bank;
import fr.byxis.fireland.economy.bank.BankAccount;
import fr.byxis.fireland.economy.bank.BankAccountRepository;
import fr.byxis.fireland.economy.bank.BankChestListener;
import fr.byxis.fireland.economy.bank.BankChests;
import fr.byxis.fireland.economy.bank.BankInspection;
import fr.byxis.fireland.economy.bank.BankItemRepository;
import fr.byxis.fireland.economy.bank.BankItems;
import fr.byxis.fireland.economy.bank.BankMenu;
import fr.byxis.fireland.economy.bank.HiddenPlayerRepository;
import fr.byxis.fireland.economy.bank.WealthRanking;
import fr.byxis.fireland.economy.booster.BoosterAnnouncer;
import fr.byxis.fireland.economy.booster.BoosterMenu;
import fr.byxis.fireland.economy.booster.BoosterMenuListener;
import fr.byxis.fireland.economy.booster.BoosterRepository;
import fr.byxis.fireland.economy.booster.Boosters;
import fr.byxis.fireland.economy.booster.CreatureMoneyListener;
import fr.byxis.fireland.economy.booster.LootBonusListener;
import fr.byxis.fireland.economy.command.BalanceCommand;
import fr.byxis.fireland.economy.command.BalanceTopCommand;
import fr.byxis.fireland.economy.command.BankCommand;
import fr.byxis.fireland.economy.command.BoosterCommand;
import fr.byxis.fireland.economy.command.EcoCommand;
import fr.byxis.fireland.economy.command.InvoicesCommand;
import fr.byxis.fireland.economy.command.PayCommand;
import fr.byxis.fireland.economy.command.TokensCommand;
import fr.byxis.fireland.economy.token.InvoiceMenu;
import fr.byxis.fireland.economy.token.LegacyTokens;
import fr.byxis.fireland.economy.token.TokenCashier;
import fr.byxis.fireland.economy.token.TokenRepository;
import fr.byxis.fireland.economy.token.Tokens;
import fr.byxis.fireland.economy.token.TokensListener;
import fr.byxis.fireland.economy.unlock.UnlockRepository;
import fr.byxis.fireland.economy.unlock.Unlocks;
import fr.byxis.fireland.economy.wallet.DeathMoneyListener;
import fr.byxis.fireland.economy.wallet.EssentialsMoney;
import fr.byxis.fireland.economy.wallet.PocketMoney;
import fr.byxis.fireland.economy.wallet.PurseRepository;
import fr.byxis.fireland.economy.wallet.Purses;
import fr.byxis.fireland.economy.wallet.VaultEconomy;
import fr.byxis.fireland.economy.wallet.Wallet;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scheduler.BukkitScheduler;

/**
 * The money, the tokens, the bank and the boosters. This is the only class that the plugin has to know to start them.
 */
public class EconomyModule
{
    private static final long TICKS_PER_SECOND = 20;
    private static final long RETRY_TICKS = 60 * TICKS_PER_SECOND;
    private static final String PHATLOOTS = "PhatLoots";
    private static final String RESET_TOKENS = "economy.tokens.reset-at-copy";
    private static final String LOOT_BONUS = "economy.booster.loot-bonus";

    private final Plugin m_plugin;
    private final Database m_database;
    private final Messages m_messages;
    private final PlayerDirectory m_players;
    private final Logger m_logger;
    private final DatabaseWorker m_worker;
    private final VaultEconomy m_vault;
    private final PurseRepository m_purseRepository;
    private final Purses m_purses;
    private final PocketMoney m_wallet;
    private final Tokens m_tokens;
    private final TokenCashier m_cashier;
    private final Unlocks m_unlocks;
    private final Bank m_bank;
    private final BankItems m_bankItems;
    private final BankChests m_bankChests;
    private final BankMenu m_bankMenu;
    private final Boosters m_boosters;
    private final BoosterMenu m_boosterMenu;
    private final List<CommandProvider> m_commands;

    /**
     * Create the module. Call it before the first player joins.
     *
     * @param _plugin   the plugin that owns the listeners and the tasks
     * @param _database the database, with the tables of {@link EconomySchema}
     * @param _messages the texts
     * @param _players  every known player
     * @param _sessions the data of the connected players
     * @param _vault    what gives the pocket money to the other plugins
     * @param _giver    gives a permission to a player, connected or not, and completes once it is stored
     */
    public EconomyModule(Plugin _plugin, Database _database, Messages _messages, PlayerDirectory _players,
            Sessions _sessions, VaultEconomy _vault, BiFunction<UUID, String, CompletableFuture<Void>> _giver)
    {
        this.m_plugin = _plugin;
        this.m_database = _database;
        this.m_messages = _messages;
        this.m_players = _players;
        this.m_logger = _plugin.getLogger();
        this.m_worker = new DatabaseWorker("economy", m_logger);
        Clock clock = Clock.systemUTC();
        EventPublisher events = _plugin.getServer().getPluginManager()::callEvent;

        this.m_vault = _vault;
        this.m_purseRepository = new PurseRepository(_database);
        this.m_purses = new Purses(m_purseRepository, m_worker.background(), m_logger);
        this.m_wallet = new PocketMoney(m_purses, events);
        this.m_tokens = new Tokens(new TokenRepository(_database, clock), m_worker.background(), events, m_logger);
        this.m_cashier = new TokenCashier(m_tokens, _messages);
        this.m_unlocks = new Unlocks(new UnlockRepository(_database), m_worker.background(), m_cashier, _giver, _messages,
                m_logger);

        BankAccountRepository accountRepository = new BankAccountRepository(_database);
        SessionStore<BankAccount> accounts = _sessions.add(accountRepository);
        this.m_bank = new Bank(accounts, m_wallet);
        this.m_bankItems = new BankItems(new BankItemRepository(_database), m_worker.background(), m_logger);
        this.m_bankChests = new BankChests(m_bank, m_bankItems, _messages);
        this.m_bankMenu = new BankMenu(m_bank, m_bankChests, _messages);

        this.m_boosters = new Boosters(new BoosterRepository(_database), m_worker.background(), m_tokens, events,
                clock, m_logger);
        this.m_boosterMenu = new BoosterMenu(m_boosters, m_cashier, m_tokens, _players, _messages, clock);

        CommandSupport support = new CommandSupport(_messages, _players);
        this.m_commands = List.of(new BalanceCommand(support, m_wallet), new PayCommand(support, m_wallet),
                new BalanceTopCommand(support,
                        new WealthRanking(m_purses, accounts, accountRepository,
                                new HiddenPlayerRepository(_database), m_worker.background()), _players),
                new EcoCommand(support, m_wallet),
                new TokensCommand(support, m_tokens),
                new InvoicesCommand(support, new InvoiceMenu(m_tokens, _players, _messages, PlayerTime.ZONE)),
                new BankCommand(support, m_bank, m_bankMenu,
                        new BankInspection(accounts, accountRepository, m_bankItems, m_worker.background(), _messages),
                        m_logger),
                new BoosterCommand(support, m_boosters, m_boosterMenu));
    }

    /**
     * Copy the old tokens the first time, then start. The loots are improved only if PhatLoots is there.
     *
     * @param _legacyTokens      the file that held the tokens before the version 6
     * @param _essentialsPlayers the folder where EssentialsX held the pocket money before the version 6
     */
    public void start(Path _legacyTokens, Path _essentialsPlayers)
    {
        Set<UUID> reset = m_plugin.getConfig().getStringList(RESET_TOKENS).stream()
                .map(UUID::fromString)
                .collect(Collectors.toUnmodifiableSet());
        new LegacyTokens(m_database, reset, m_logger).copy(_legacyTokens);
        new EssentialsMoney(m_purseRepository, m_logger).copy(_essentialsPlayers);
        m_tokens.cancelPending();
        m_unlocks.load();
        m_purses.load();
        m_vault.open(m_purses, m_players);
        m_boosters.load();
        register(new EconomySaveListener(m_purses, m_tokens, m_bankChests), new TokensListener(m_tokens),
                new BoosterAnnouncer(m_players, m_messages),
                new BoosterMenuListener(m_boosterMenu),
                new CreatureMoneyListener(m_boosters, m_wallet, m_messages, RandomGenerator.getDefault()),
                new DeathMoneyListener(m_wallet, this::killPercent, m_messages));
        BukkitScheduler scheduler = m_plugin.getServer().getScheduler();
        register(new BankChestListener(m_bankChests, m_bankMenu, m_messages,
                task -> scheduler.runTask(m_plugin, task)));
        if (m_plugin.getServer().getPluginManager().isPluginEnabled(PHATLOOTS))
        {
            register(new LootBonusListener(m_boosters, m_plugin.getConfig().getDoubleList(LOOT_BONUS)));
        }
        else
        {
            m_logger.warning("PhatLoots is missing, so the boosters do not improve the loots");
        }

        scheduler.runTaskTimer(m_plugin, m_worker::runAnswers, 1, 1);
        scheduler.runTaskTimer(m_plugin, m_boosters::tick, TICKS_PER_SECOND, TICKS_PER_SECOND);
        scheduler.runTaskTimer(m_plugin, this::retry, RETRY_TICKS, RETRY_TICKS);
    }

    /**
     * Save everything. Call it when the server stops, before the inventories of the players close and before the
     * database closes.
     */
    public void stop()
    {
        m_bankChests.closeAll();
        m_bankChests.saveAll();
        m_purses.saveAll();
        m_tokens.saveAll();
        retry();
        m_worker.close();
        if (countWaitingGifts() + m_bankItems.countUnsaved() + m_boosters.countUnsaved()
                + m_purses.countUnsaved() > 0)
        {
            m_logger.log(Level.SEVERE, "{0} gifts, {1} bank chests and {2} changes of boosters are lost, and"
                    + " the money of {3} players is old. The gifts and the boosters are in this log", new Object[] {countWaitingGifts(),
                    m_bankItems.countUnsaved(), m_boosters.countUnsaved(), m_purses.countUnsaved()});
        }
    }

    /**
     * Get the pocket money.
     *
     * @return the wallet
     */
    public Wallet wallet()
    {
        return m_wallet;
    }

    /**
     * Get the tokens.
     *
     * @return the tokens
     */
    public Tokens tokens()
    {
        return m_tokens;
    }

    /**
     * Get what sells something for tokens.
     *
     * @return the cashier
     */
    public TokenCashier cashier()
    {
        return m_cashier;
    }

    /**
     * Get what sells a permission for tokens, such as a skin.
     *
     * @return the permissions to sell
     */
    public Unlocks unlocks()
    {
        return m_unlocks;
    }

    /**
     * Get the money and the level of the banks.
     *
     * @return the bank
     */
    public Bank bank()
    {
        return m_bank;
    }

    /**
     * Get the boosters.
     *
     * @return the boosters
     */
    public Boosters boosters()
    {
        return m_boosters;
    }

    /**
     * Get the menu of the boosters, for the intendant.
     *
     * @return the menu
     */
    public BoosterMenu boosterMenu()
    {
        return m_boosterMenu;
    }

    /**
     * Get the menu of the bank, for the bankers.
     *
     * @return the menu
     */
    public BankMenu bankMenu()
    {
        return m_bankMenu;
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

    private int countWaitingGifts()
    {
        return m_tokens.waitingGifts() + m_tokens.countUnsaved();
    }

    private int killPercent()
    {
        return m_boosters.active().map(booster -> booster.level().killPercent()).orElse(0);
    }

    private void retry()
    {
        m_tokens.retryGifts();
        m_tokens.retryReads();
        m_boosters.retrySaves();
    }
}
