package fr.byxis.fireland.economy.wallet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.event.RecordingEventPublisher;
import fr.byxis.fireland.economy.Reason;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.List;
import java.util.logging.Logger;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class VaultWalletTest
{
    private final RecordingEventPublisher m_events = new RecordingEventPublisher();
    private Player m_player;
    private double m_balance = 10.5;
    private boolean m_isBroken;
    private Wallet m_wallet;

    @BeforeEach
    void setUp()
    {
        m_player = MockBukkit.mock().addPlayer();
        Economy economy = (Economy) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {Economy.class},
                (proxy, method, arguments) -> switch (method.getName())
                {
                    case "getBalance" -> m_balance;
                    case "has" -> m_balance >= (double) arguments[1];
                    case "withdrawPlayer" -> change(-(double) arguments[1]);
                    case "depositPlayer" -> change((double) arguments[1]);
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        m_wallet = new VaultWallet(economy, m_events, Logger.getLogger("test"));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private EconomyResponse change(double _amount)
    {
        if (m_isBroken)
        {
            return new EconomyResponse(0, m_balance, EconomyResponse.ResponseType.FAILURE, "broken by the test");
        }
        m_balance += _amount;
        return new EconomyResponse(_amount, m_balance, EconomyResponse.ResponseType.SUCCESS, null);
    }

    private static BigDecimal money(String _amount)
    {
        return new BigDecimal(_amount);
    }

    private List<String> events()
    {
        return m_events.events().stream().map(MoneyChangedEvent.class::cast)
                .map(event -> event.getAmount() + " " + event.getReason()).toList();
    }

    @Test
    void paysAndReceives()
    {
        assertTrue(m_wallet.pay(m_player, money("10.5"), Reason.SHOP));
        assertFalse(m_wallet.pay(m_player, money("0.01"), Reason.SHOP));
        assertTrue(m_wallet.give(m_player, money("3"), Reason.QUEST));

        assertEquals(money("3.0"), m_wallet.balance(m_player));
        assertEquals(List.of("-10.5 SHOP", "3 QUEST"), events());
    }

    @Test
    void acceptsZeroButNothingNegative()
    {
        assertTrue(m_wallet.pay(m_player, BigDecimal.ZERO, Reason.SHOP));
        assertTrue(m_wallet.give(m_player, BigDecimal.ZERO, Reason.SHOP));
        assertThrows(IllegalArgumentException.class, () -> m_wallet.pay(m_player, money("-1"), Reason.SHOP));
        assertThrows(IllegalArgumentException.class, () -> m_wallet.give(m_player, money("-1"), Reason.SHOP));
        assertEquals(List.of(), events());
    }

    @Test
    void tellsWhenTheEconomyPluginRefuses()
    {
        m_isBroken = true;
        assertFalse(m_wallet.pay(m_player, money("1"), Reason.SHOP));
        assertFalse(m_wallet.give(m_player, money("1"), Reason.SHOP));
        assertEquals(List.of(), events());
    }
}
