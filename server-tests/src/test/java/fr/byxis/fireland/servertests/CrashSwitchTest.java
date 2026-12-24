package fr.byxis.fireland.servertests;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.token.TokensChangedEvent;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class CrashSwitchTest
{
    private final AtomicInteger m_crashes = new AtomicInteger();
    private final CrashSwitch m_switch = new CrashSwitch(m_crashes::incrementAndGet);

    @Test
    void crashesAtOnce()
    {
        m_switch.crash();

        assertEquals(1, m_crashes.get());
    }

    @Test
    void ignoresThePaymentsUntilItIsArmed()
    {
        m_switch.onTokensChanged(change(-5));

        assertEquals(0, m_crashes.get());
    }

    @Test
    void crashesAfterAPaymentOnceArmed()
    {
        m_switch.crashAfterPayment();

        m_switch.onTokensChanged(change(-5));

        assertEquals(1, m_crashes.get());
    }

    @Test
    void ignoresTheTokensThatAreGiven()
    {
        m_switch.crashAfterPayment();

        m_switch.onTokensChanged(change(5));

        assertEquals(0, m_crashes.get());
    }

    private static TokensChangedEvent change(int _amount)
    {
        return new TokensChangedEvent(UUID.randomUUID(), _amount, 10, Reason.BOOSTER);
    }
}
