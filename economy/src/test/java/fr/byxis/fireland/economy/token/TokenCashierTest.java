package fr.byxis.fireland.economy.token;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.task.Background;
import java.sql.SQLException;
import java.time.Clock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class TokenCashierTest
{
    private static final Purchase SKIN = Purchase.of(10, Reason.SKIN, "AK-47");

    private final Deque<Runnable> m_background = new ArrayDeque<>();
    private final List<Integer> m_delivered = new ArrayList<>();
    private EconomyServer m_server;
    private PlayerMock m_player;
    private TokenCashier m_cashier;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new EconomyServer();
        m_player = m_server.join("Anna");
        m_server.tokens().give(m_player.getUniqueId(), 25, Reason.QUEST, "");
        m_server.tokens().saveAll();
        Tokens slowTokens = new Tokens(new TokenRepository(m_server.database().get(), Clock.systemUTC()),
                new Background(m_background::add, Runnable::run, EconomyServer.logger()), m_server.events(),
                EconomyServer.logger());
        m_cashier = new TokenCashier(slowTokens, m_server.messages());
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void charge(Purchase _purchase)
    {
        m_cashier.charge(m_player, _purchase, invoice -> m_delivered.add(invoice.balanceAfter()));
    }

    private List<String> answer()
    {
        while (!m_background.isEmpty())
        {
            m_background.poll().run();
        }
        return EconomyServer.read(m_player);
    }

    @Test
    void chargesADoubleClickOnce()
    {
        charge(SKIN);
        charge(SKIN);
        assertEquals(List.of("tokens.paid"), answer());

        charge(SKIN);
        assertEquals(List.of("tokens.paid"), answer());
        assertEquals(List.of(15, 5), m_delivered);
    }

    @Test
    void deliversNothingWithoutPayment() throws SQLException
    {
        charge(Purchase.of(26, Reason.SKIN, "AK-47"));
        assertEquals(List.of("tokens.not-enough"), answer());

        m_server.database().hide("economy_invoices");
        charge(SKIN);
        assertEquals(List.of("economy.unavailable"), answer());
        assertEquals(List.of(), m_delivered);
    }

    @Test
    void tellsWhenNothingIsBought()
    {
        List<String> refused = new ArrayList<>();
        m_cashier.charge(m_player, SKIN, invoice -> m_delivered.add(1), () -> refused.add("first"));
        m_cashier.charge(m_player, SKIN, invoice -> m_delivered.add(2), () -> refused.add("double click"));
        answer();
        m_cashier.charge(m_player, Purchase.of(26, Reason.SKIN, ""), invoice -> m_delivered.add(3),
                () -> refused.add("poor"));
        answer();

        assertEquals(List.of(1), m_delivered);
        assertEquals(List.of("double click", "poor"), refused);
    }

    @Test
    void doesNotAnnounceTheSmallPaymentsOfAnOperation()
    {
        charge(SKIN.groupedAs("craft"));
        assertEquals(List.of(), answer());
        assertEquals(List.of(15), m_delivered);
    }
}
