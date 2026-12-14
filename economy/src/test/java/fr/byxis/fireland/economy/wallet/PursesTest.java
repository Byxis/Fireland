package fr.byxis.fireland.economy.wallet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.task.Background;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import net.milkbowl.vault.economy.EconomyResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class PursesTest
{
    private static final UUID AWAY = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private final Queue<Runnable> m_background = new ArrayDeque<>();

    @TempDir
    private Path m_folder;

    private EconomyServer m_server;
    private PlayerMock m_player;
    private PurseRepository m_repository;
    private Purses m_purses;
    private PocketMoney m_money;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new EconomyServer();
        m_player = m_server.join("Anna");
        m_repository = new PurseRepository(m_server.database().get());
        m_purses = new Purses(m_repository, new Background(m_background::add, Runnable::run, EconomyServer.logger()),
                EconomyServer.logger());
        m_money = new PocketMoney(m_purses, m_server.events());
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private static BigDecimal money(String _amount)
    {
        return new BigDecimal(_amount);
    }

    private void runBackground()
    {
        while (!m_background.isEmpty())
        {
            m_background.remove().run();
        }
    }

    private List<String> changes()
    {
        return m_server.events().events().stream().filter(MoneyChangedEvent.class::isInstance)
                .map(MoneyChangedEvent.class::cast).map(event -> event.getAmount() + " " + event.getReason()).toList();
    }

    @Test
    void paysAndReceives()
    {
        assertTrue(m_money.give(m_player, money("10.5"), Reason.QUEST));
        assertTrue(m_money.pay(m_player, money("10.004"), Reason.SHOP));
        assertFalse(m_money.pay(m_player, money("0.51"), Reason.SHOP));

        assertEquals(money("0.50"), m_money.balance(m_player));
        assertEquals(List.of("10.50 QUEST", "-10.00 SHOP"), changes());
    }

    @Test
    void acceptsZeroButNothingNegativeNorTooHigh()
    {
        assertTrue(m_money.pay(m_player, BigDecimal.ZERO, Reason.SHOP));
        assertThrows(IllegalArgumentException.class, () -> m_money.pay(m_player, money("-1"), Reason.SHOP));
        assertThrows(IllegalArgumentException.class, () -> m_money.give(m_player, money("-1"), Reason.SHOP));
        assertTrue(m_money.change(AWAY, Purses.MAXIMUM, Reason.STAFF));
        assertFalse(m_money.change(AWAY, money("0.01"), Reason.STAFF));
        assertEquals(List.of(), changes());
    }

    @Test
    void savesTheMoneyAsItWasAtTheMomentOfTheSave()
    {
        m_purses.add(AWAY, money("5"));
        m_purses.saveAll();
        m_purses.add(AWAY, money("1"));
        runBackground();
        assertEquals(Map.of(AWAY, money("5.00")), m_repository.load());
        assertEquals(1, m_purses.countUnsaved());

        m_purses.save(m_player.getUniqueId());
        m_purses.save(AWAY);
        runBackground();
        assertEquals(Map.of(AWAY, money("6.00")), m_repository.load());
        assertEquals(0, m_purses.countUnsaved());
    }

    @Test
    void keepsTheMoneyWhileTheDatabaseIsDown() throws SQLException
    {
        m_purses.add(AWAY, money("5"));
        m_server.database().hide("economy_pocket_money");
        m_purses.saveAll();
        runBackground();
        assertEquals(1, m_purses.countUnsaved());

        m_server.database().show("economy_pocket_money");
        m_purses.saveAll();
        runBackground();
        assertEquals(Map.of(AWAY, money("5.00")), m_repository.load());
    }

    @Test
    void copiesTheMoneyOfEssentialsOnlyOnce() throws IOException
    {
        UUID poor = UUID.randomUUID();
        Files.writeString(m_folder.resolve(AWAY + ".yml"), "money: '38792.400000000000000300000000000'\n");
        Files.writeString(m_folder.resolve(poor + ".yml"), "last-account-name: Bob\n");
        Files.writeString(m_folder.resolve(UUID.randomUUID() + ".yml"), "money: 'a lot'\n");
        Files.writeString(m_folder.resolve("notes.txt"), "nothing");
        EssentialsMoney essentials = new EssentialsMoney(m_repository, EconomyServer.logger());
        essentials.copy(m_folder.resolve("missing"));
        assertEquals(Map.of(), m_repository.load());

        essentials.copy(m_folder);
        Map<UUID, BigDecimal> copied = Map.of(AWAY, money("38792.40"), poor, money("0.00"));
        assertEquals(copied, m_repository.load());

        Files.writeString(m_folder.resolve(AWAY + ".yml"), "money: '1'\n");
        essentials.copy(m_folder);
        assertEquals(copied, m_repository.load());
    }

    @Test
    void givesTheMoneyToTheOtherPlugins()
    {
        VaultEconomy vault = new VaultEconomy();
        assertEquals(EconomyResponse.ResponseType.FAILURE, vault.depositPlayer(m_player, 5).type);
        assertEquals(0, vault.getBalance(m_player));

        vault.open(m_purses, m_server.players());
        assertTrue(vault.depositPlayer(m_player, 5.25).transactionSuccess());
        assertEquals(4.25, vault.withdrawPlayer("anna", 1).balance);
        assertTrue(vault.has("Anna", "world", 4.25));
        assertFalse(vault.has(m_player, 4.26));
        assertFalse(vault.withdrawPlayer(m_player, 4.26).transactionSuccess());
        assertFalse(vault.withdrawPlayer(m_player, -1).transactionSuccess());
        assertFalse(vault.depositPlayer(m_player, Double.NaN).transactionSuccess());
        assertFalse(vault.depositPlayer("nobody", 1).transactionSuccess());
        assertEquals("12.50$", vault.format(12.5));
        assertEquals(EconomyResponse.ResponseType.NOT_IMPLEMENTED, vault.bankBalance("bank").type);
    }
}
