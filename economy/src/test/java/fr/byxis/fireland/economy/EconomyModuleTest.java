package fr.byxis.fireland.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.permission.PermissionRegistrar;
import fr.byxis.fireland.core.session.PlayerDataSaveEvent;
import fr.byxis.fireland.core.session.Sessions;
import fr.byxis.fireland.economy.token.TokenRepository;
import fr.byxis.fireland.economy.wallet.PurseRepository;
import fr.byxis.fireland.economy.wallet.VaultEconomy;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class EconomyModuleTest
{
    private static final int MAXIMUM_TICKS = 500;

    @TempDir
    private Path m_folder;

    private final VaultEconomy m_vault = new VaultEconomy();
    private EconomyServer m_server;
    private Sessions m_sessions;
    private EconomyModule m_module;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new EconomyServer();
        m_sessions = new Sessions(m_server.get().getPluginManager()::callEvent, EconomyServer.logger());
        m_module = new EconomyModule(m_server.plugin(), m_server.database().get(), m_server.messages(),
                m_server.players(), m_sessions, m_vault,
                (player, permission) -> CompletableFuture.completedFuture(null));
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void waitForBalance(UUID _player, int _balance) throws InterruptedException
    {
        Optional<Integer> expected = Optional.of(_balance);
        for (int i = 0; i < MAXIMUM_TICKS && !m_module.tokens().balance(_player).equals(expected); i++)
        {
            m_server.get().getScheduler().performOneTick();
            Thread.sleep(10);
        }
        assertEquals(expected, m_module.tokens().balance(_player));
    }

    @Test
    void copiesTheOldTokensThenKeepsWhatWasGivenJustBeforeTheStop() throws IOException, InterruptedException
    {
        UUID player = UUID.randomUUID();
        Path file = Files.writeString(m_folder.resolve("jetonsdb.yml"), player + ": 12\n");
        m_module.start(file, m_folder);
        m_module.tokens().connect(player);
        waitForBalance(player, 12);

        m_module.tokens().give(player, 3, Reason.QUEST, "");
        m_module.stop();
        assertEquals(15, new TokenRepository(m_server.database().get(), Clock.systemUTC()).findBalance(player));
    }

    @Test
    void copiesTheOldMoneyThenGivesItToTheOtherPlugins() throws IOException
    {
        PlayerMock player = m_server.join("Anna");
        Files.writeString(m_folder.resolve(player.getUniqueId() + ".yml"), "money: '12.5'\n");
        assertFalse(m_vault.isEnabled());
        m_module.start(m_folder.resolve("jetonsdb.yml"), m_folder);

        assertTrue(m_vault.isEnabled());
        assertEquals(12.5, m_vault.getBalance(player));
        assertTrue(m_vault.depositPlayer(player, 1).transactionSuccess());
        m_module.stop();
        assertEquals(Map.of(player.getUniqueId(), new BigDecimal("13.50")),
                new PurseRepository(m_server.database().get()).load());
    }

    private void waitForStoredMoney(Map<UUID, BigDecimal> _expected) throws InterruptedException
    {
        PurseRepository repository = new PurseRepository(m_server.database().get());
        for (int i = 0; i < MAXIMUM_TICKS && !repository.load().equals(_expected); i++)
        {
            Thread.sleep(10);
        }
        assertEquals(_expected, repository.load());
    }

    @Test
    void savesWithTheWorldAndWhenAPlayerLeaves() throws InterruptedException
    {
        PlayerMock anna = m_server.join("Anna");
        PlayerMock boris = m_server.join("Boris");
        m_module.start(m_folder.resolve("jetonsdb.yml"), m_folder);
        m_vault.depositPlayer(anna, 5);
        m_vault.depositPlayer(boris, 7);

        m_server.get().getPluginManager().callEvent(new PlayerDataSaveEvent(anna.getUniqueId()));
        waitForStoredMoney(Map.of(anna.getUniqueId(), new BigDecimal("5.00")));

        m_sessions.saveAll();
        waitForStoredMoney(Map.of(anna.getUniqueId(), new BigDecimal("5.00"),
                boris.getUniqueId(), new BigDecimal("7.00")));
        m_module.stop();
    }

    @Test
    void declaresItsCommandsAndPermissions()
    {
        assertEquals(List.of("balance", "pay", "baltop", "eco", "tokens", "invoices", "bank", "booster"),
                m_module.commands().stream().map(command -> command.build().getName()).toList());
        assertTrue(m_module.commands().stream().noneMatch(command -> command.description().isBlank()));
        new PermissionRegistrar(m_server.get().getPluginManager()).register(List.of(EconomyPermission.values()));
    }
}
