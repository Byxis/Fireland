package fr.byxis.fireland.economy.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.economy.EconomyPermission;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.bank.BankAccount;
import fr.byxis.fireland.economy.bank.BankAccountRepository;
import fr.byxis.fireland.economy.bank.HiddenPlayerRepository;
import fr.byxis.fireland.economy.bank.WealthRanking;
import fr.byxis.fireland.economy.wallet.PocketMoney;
import fr.byxis.fireland.economy.wallet.PurseRepository;
import fr.byxis.fireland.economy.wallet.Purses;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class MoneyCommandsTest
{
    private static final UUID AWAY = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private EconomyServer m_server;
    private PlayerMock m_anna;
    private PlayerMock m_bob;
    private Purses m_purses;
    private PocketMoney m_money;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new EconomyServer();
        m_anna = m_server.join("Anna");
        m_bob = m_server.join("Bob");
        m_server.players().register(AWAY, "Carl");
        m_purses = new Purses(new PurseRepository(m_server.database().get()), m_server.background(),
                EconomyServer.logger());
        m_money = new PocketMoney(m_purses, m_server.events());
        m_money.give(m_anna, new BigDecimal("10"), Reason.QUEST);
        m_server.register(new BalanceCommand(m_server.commandSupport(), m_money));
        m_server.register(new PayCommand(m_server.commandSupport(), m_money));
        m_server.register(new EcoCommand(m_server.commandSupport(), m_money));
        m_server.allow(m_anna, EconomyPermission.MONEY_VIEW, EconomyPermission.MONEY_PAY);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private List<String> run(CommandSender _sender, String _command) throws CommandSyntaxException
    {
        return m_server.run(_sender, _command);
    }

    private void assertBalances(String _anna, String _bob)
    {
        assertEquals(new BigDecimal(_anna), m_money.balance(m_anna));
        assertEquals(new BigDecimal(_bob), m_money.balance(m_bob));
    }

    @Test
    void showsTheMoney() throws CommandSyntaxException
    {
        assertEquals(List.of("money.balance"), run(m_anna, "balance"));
        assertThrows(CommandSyntaxException.class, () -> run(m_anna, "balance Carl"));
        assertEquals(List.of("money.balance-other"), run(m_server.get().getConsoleSender(), "balance Carl"));
    }

    @Test
    void sendsMoneyToAPlayer() throws CommandSyntaxException
    {
        assertEquals(List.of("money.sent"), run(m_anna, "pay Bob 4.5"));
        assertEquals(List.of("money.received"), EconomyServer.read(m_bob));
        assertBalances("5.50", "4.50");
    }

    @Test
    void refusesAPaymentThatIsNotPossible() throws CommandSyntaxException
    {
        assertEquals(List.of("money.not-enough"), run(m_anna, "pay Bob 10.01"));
        assertEquals(List.of("money.self"), run(m_anna, "pay Anna 1"));
        assertEquals(List.of("command.not-connected"), run(m_anna, "pay Carl 1"));
        assertThrows(CommandSyntaxException.class, () -> run(m_anna, "pay Bob 0.5"));
        assertThrows(CommandSyntaxException.class, () -> run(m_anna, "pay Bob -5"));
        assertBalances("10.00", "0.00");
    }

    @Test
    void givesTheMoneyBackWhenTheOtherPlayerHasTooMuch() throws CommandSyntaxException
    {
        m_money.give(m_bob, Purses.MAXIMUM, Reason.STAFF);
        assertEquals(List.of("money.refused"), run(m_anna, "pay Bob 1"));
        assertEquals(new BigDecimal("10.00"), m_money.balance(m_anna));
    }

    @Test
    void ranksThePlayersWithTheMoneyOfTheirBank() throws CommandSyntaxException, SQLException
    {
        BankAccountRepository banks = new BankAccountRepository(m_server.database().get());
        WealthRanking ranking = createRanking(banks);
        banks.save(AWAY, new BankAccount(500, 0));
        banks.save(m_anna.getUniqueId(), new BankAccount(3, 0));
        m_server.accounts().update(m_bob.getUniqueId(), account -> new BankAccount(40, 0));
        List<String> richest = new ArrayList<>();
        ranking.read(players -> players.forEach(player -> richest.add(player.player() + " " + player.total())),
                () -> richest.add("failure"));
        assertEquals(List.of(AWAY + " 500", m_bob.getUniqueId() + " 40", m_anna.getUniqueId() + " 10.00"), richest);

        m_server.register(new BalanceTopCommand(m_server.commandSupport(), ranking, m_server.players()));
        m_server.allow(m_anna, EconomyPermission.MONEY_TOP);
        assertEquals(List.of("money.top.title", "money.top.line", "money.top.line", "money.top.line"),
                run(m_anna, "baltop 9"));
        m_server.database().hide("economy_bank_accounts");
        assertEquals(List.of("economy.unavailable"), run(m_anna, "baltop"));
        m_server.database().show("economy_bank_accounts");
    }

    private WealthRanking createRanking(BankAccountRepository _banks)
    {
        return new WealthRanking(m_purses, m_server.accounts(), _banks,
                new HiddenPlayerRepository(m_server.database().get()), m_server.background());
    }

    @Test
    void hidesAPlayerFromTheRanking() throws CommandSyntaxException
    {
        m_server.register(new BalanceTopCommand(m_server.commandSupport(),
                createRanking(new BankAccountRepository(m_server.database().get())), m_server.players()));
        m_server.allow(m_anna, EconomyPermission.MONEY_TOP);
        assertThrows(CommandSyntaxException.class, () -> run(m_anna, "baltop hide Anna"));
        CommandSender console = m_server.get().getConsoleSender();
        assertEquals(List.of("money.top.nobody"), run(console, "baltop hidden"));

        assertEquals(List.of("money.top.hide"), run(console, "baltop hide Anna"));
        assertEquals(List.of("money.top.unchanged"), run(console, "baltop hide Anna"));
        assertEquals(List.of("money.top.hidden"), run(console, "baltop hidden"));
        assertEquals(List.of("money.top.title"), run(m_anna, "baltop"));

        assertEquals(List.of("money.top.show"), run(console, "baltop show Anna"));
        assertEquals(List.of("money.top.title", "money.top.line"), run(m_anna, "baltop"));
    }

    @Test
    void letsTheStaffChangeTheMoney() throws CommandSyntaxException
    {
        assertThrows(CommandSyntaxException.class, () -> run(m_anna, "eco give Anna 5"));
        CommandSender console = m_server.get().getConsoleSender();
        assertEquals(List.of("money.changed"), run(console, "eco give Anna 100"));
        assertEquals(List.of("money.given"), EconomyServer.read(m_anna));
        assertEquals(List.of("money.changed"), run(console, "eco take Anna 60"));
        assertEquals(List.of("money.refused"), run(console, "eco take Anna 60"));
        assertBalances("50.00", "0.00");
        assertEquals(List.of("money.changed"), run(console, "eco set Carl 7.25"));
        assertEquals(new BigDecimal("7.25"), m_money.balance(AWAY));
        assertEquals(List.of("command.unknown-player"), run(console, "eco give Nobody 1"));
    }
}
