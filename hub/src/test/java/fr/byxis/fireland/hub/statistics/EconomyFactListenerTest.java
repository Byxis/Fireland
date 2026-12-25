package fr.byxis.fireland.hub.statistics;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.analytics.fact.Fact;
import fr.byxis.fireland.analytics.fact.FactRecorder;
import fr.byxis.fireland.analytics.fact.PlayerFacts;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.token.TokensChangedEvent;
import fr.byxis.fireland.economy.wallet.MoneyChangedEvent;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class EconomyFactListenerTest
{
    private final List<Fact> m_facts = new ArrayList<>();
    private final FactRecorder m_recorder = new FactRecorder(m_facts::addAll, 100, Logger.getLogger("test"));
    private final EconomyFactListener m_listener =
            new EconomyFactListener(new PlayerFacts(m_recorder, Clock.systemUTC(), "6.0"));
    private PlayerMock m_player;

    @BeforeEach
    void setUp()
    {
        m_player = MockBukkit.mock().addPlayer("Player");
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void changeMoney(String _amount, Reason _reason)
    {
        m_listener.onMoneyChanged(new MoneyChangedEvent(m_player, new BigDecimal(_amount), _reason));
    }

    private void changeTokens(UUID _player, int _amount, Reason _reason)
    {
        m_listener.onTokensChanged(new TokensChangedEvent(_player, _amount, 500, _reason));
    }

    private List<String> recorded()
    {
        m_recorder.flush();
        return m_facts.stream().map(fact -> fact.type() + " " + fact.subject() + " " + fact.amount()).toList();
    }

    @Test
    void recordsWhereTheMoneyComesFromAndWhereItGoes()
    {
        changeMoney("12.5", Reason.SALE);
        changeMoney("-100", Reason.SHOP);

        assertEquals(List.of("MONEY_EARNED SALE 12.5", "MONEY_SPENT SHOP 100"), recorded());
    }

    @Test
    void ignoresTheTransfersWithTheBank()
    {
        changeMoney("-100", Reason.BANK_TRANSFER);

        assertEquals(List.of(), recorded());
    }

    @Test
    void recordsTheTokensOfTheConnectedPlayers()
    {
        changeTokens(m_player.getUniqueId(), 5, Reason.QUEST);
        changeTokens(m_player.getUniqueId(), -200, Reason.SKIN);
        changeTokens(UUID.randomUUID(), 10, Reason.ZONE);

        assertEquals(List.of("TOKENS_EARNED QUEST 5", "TOKENS_SPENT SKIN 200"), recorded());
    }
}
