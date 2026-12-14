package fr.byxis.fireland.economy.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.economy.EconomyPermission;
import fr.byxis.fireland.economy.EconomyServer;
import java.sql.SQLException;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BankTest
{
    private EconomyServer m_server;
    private PlayerMock m_player;
    private Bank m_bank;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new EconomyServer();
        m_player = m_server.join("Anna");
        m_bank = new Bank(m_server.accounts(), m_server.wallet());
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private String pocket()
    {
        return m_server.wallet().balance(m_player).toPlainString();
    }

    @Test
    void offersEachLevelForTheMoneyItCanHold()
    {
        m_server.wallet().set(m_player, "93500");
        List<Integer> maximums = IntStream.rangeClosed(0, BankLevel.MAXIMUM).map(number ->
        {
            int maximum = BankLevel.of(m_bank.account(m_player).level()).maximumMoney();
            assertEquals(number < BankLevel.MAXIMUM ? Bank.UpgradeResult.UPGRADED : Bank.UpgradeResult.MAXIMUM,
                    m_bank.upgrade(m_player));
            return maximum;
        }).boxed().toList();

        assertEquals(List.of(1000, 2500, 5000, 10_000, 25_000, 50_000, 100_000), maximums);
        assertEquals("0", pocket());
    }

    @Test
    void refusesALevelThatIsTooExpensive()
    {
        m_server.wallet().set(m_player, "999.99");
        assertEquals(Bank.UpgradeResult.TOO_EXPENSIVE, m_bank.upgrade(m_player));
        assertEquals(BankAccount.EMPTY, m_bank.account(m_player));
        assertEquals("999.99", pocket());
    }

    @Test
    void keepsTheCentsInThePocket()
    {
        m_server.wallet().set(m_player, "99.75");
        assertEquals(99, m_bank.deposit(m_player, 100));
        assertEquals("0.75", pocket());
        assertEquals(0, m_bank.deposit(m_player, 100));
        assertEquals(99, m_bank.account(m_player).money());
    }

    @Test
    void depositsOnlyWhatFits()
    {
        m_server.wallet().set(m_player, "2000");
        assertEquals(100, m_bank.deposit(m_player, 100));
        assertEquals(900, m_bank.deposit(m_player, Integer.MAX_VALUE));
        assertEquals(0, m_bank.deposit(m_player, 1));
        assertEquals("1000", pocket());

        m_bank.replaceMoney(m_player, 5000);
        assertEquals(0, m_bank.deposit(m_player, 1));
    }

    @Test
    void withdrawsWhatIsThere()
    {
        m_bank.replaceMoney(m_player, 150);
        assertEquals(100, m_bank.withdraw(m_player, 100));
        assertEquals(50, m_bank.withdraw(m_player, 100));
        assertEquals(0, m_bank.withdraw(m_player, 100));
        assertEquals("150", pocket());
        assertEquals(List.of("100 BANK_TRANSFER", "50 BANK_TRANSFER"), m_server.wallet().changes());
    }

    @Test
    void movesNothingWhenTheWalletRefuses()
    {
        m_server.wallet().set(m_player, "500");
        m_bank.replaceMoney(m_player, 100);
        m_server.wallet().breakDown();

        assertEquals(0, m_bank.deposit(m_player, 100));
        assertEquals(0, m_bank.withdraw(m_player, 100));
        assertEquals(100, m_bank.account(m_player).money());
    }

    @Test
    void multipliesTheSlotsWithTheBestRank()
    {
        assertEquals(9, m_bank.slots(m_player));
        m_server.allow(m_player, EconomyPermission.BANK_BONUS_1);
        assertEquals(18, m_bank.slots(m_player));
        m_server.allow(m_player, EconomyPermission.BANK_BONUS_3);
        assertEquals(36, m_bank.slots(m_player));
        m_bank.replaceLevel(m_player, 6);
        assertEquals(216, m_bank.slots(m_player));
    }

    @Test
    void storesTheAccount()
    {
        BankAccountRepository repository = new BankAccountRepository(m_server.database().get());
        repository.save(m_player.getUniqueId(), new BankAccount(10, 1));
        repository.save(m_player.getUniqueId(), new BankAccount(20, 2));
        assertEquals(new BankAccount(20, 2), repository.load(m_player.getUniqueId()));
    }
}
