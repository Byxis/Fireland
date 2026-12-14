package fr.byxis.fireland.economy.wallet;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.economy.EconomyServer;
import java.util.List;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class DeathMoneyListenerTest
{
    private final MemoryWallet m_wallet = new MemoryWallet();
    private PlayerMock m_killed;
    private PlayerMock m_killer;
    private int m_bonus;

    @BeforeEach
    void setUp()
    {
        ServerMock server = MockBukkit.mock();
        m_killed = server.addPlayer("Anna");
        m_killer = server.addPlayer("Ben");
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private List<String> die()
    {
        new DeathMoneyListener(m_wallet, () -> m_bonus, TestMessages.create()).onDeath(new PlayerDeathEvent(m_killed,
                DamageSource.builder(DamageType.GENERIC).build(), List.of(), 0, ""));
        return m_wallet.changes();
    }

    @Test
    void takesHalfOfTheMoneyWithoutKiller()
    {
        m_wallet.set(m_killed, "10.05");
        assertEquals(List.of("-5.02 DEATH"), die());
        assertEquals(List.of("death.loss"), EconomyServer.read(m_killed));
    }

    @Test
    void givesTheMoneyToTheKiller()
    {
        m_wallet.set(m_killed, "100");
        m_killed.setKiller(m_killer);
        assertEquals(List.of("-50.00 DEATH", "50.00 KILL"), die());
        assertEquals(List.of("death.gain"), EconomyServer.read(m_killer));
    }

    @Test
    void addsTheBonusOfTheBooster()
    {
        m_bonus = 15;
        m_wallet.set(m_killed, "100");
        m_killed.setKiller(m_killer);
        assertEquals(List.of("-50.00 DEATH", "50.00 KILL", "7.50 BOOSTER"), die());
    }

    @Test
    void givesNothingToAPlayerWhoKilledThemselves()
    {
        m_wallet.set(m_killed, "100");
        m_killed.setKiller(m_killed);
        assertEquals(List.of("-50.00 DEATH"), die());
    }

    @Test
    void saysNothingWithoutMoney()
    {
        m_wallet.set(m_killed, "0.01");
        m_killed.setKiller(m_killer);
        assertEquals(List.of(), die());
        assertEquals(List.of(), EconomyServer.read(m_killed));
        assertEquals(List.of(), EconomyServer.read(m_killer));
    }
}
