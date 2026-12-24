package fr.byxis.fireland.economy.unlock;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.token.Purchase;
import fr.byxis.fireland.economy.token.TokenCashier;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class UnlocksTest
{
    private static final String PERMISSION = "csp.skin.Winter";

    private final List<String> m_given = new ArrayList<>();
    private final List<String> m_answers = new ArrayList<>();
    private CompletableFuture<Void> m_storage = CompletableFuture.completedFuture(null);
    private EconomyServer m_server;
    private PlayerMock m_anna;
    private Unlocks m_unlocks;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new EconomyServer();
        m_anna = m_server.join("Anna");
        m_server.tokens().give(m_anna.getUniqueId(), 25, Reason.QUEST, "");
        m_unlocks = restart();
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private Unlocks restart()
    {
        Unlocks unlocks = new Unlocks(new UnlockRepository(m_server.database().get()), m_server.background(),
                new TokenCashier(m_server.tokens(), m_server.messages()), this::give, m_server.messages(),
                EconomyServer.logger());
        unlocks.load();
        return unlocks;
    }

    private CompletableFuture<Void> give(UUID _player, String _permission)
    {
        assertEquals(m_anna.getUniqueId(), _player);
        m_given.add(_permission);
        return m_storage;
    }

    private void buy(int _price)
    {
        m_unlocks.sell(m_anna, Purchase.of(_price, Reason.SKIN, "Winter"), PERMISSION, () -> m_answers.add("given"));
    }

    private Optional<Integer> balance()
    {
        return m_server.tokens().balance(m_anna.getUniqueId());
    }

    @Test
    void givesWhatIsPaidOnce()
    {
        buy(10);
        assertEquals(List.of("tokens.paid"), EconomyServer.read(m_anna));
        assertEquals(List.of("given"), m_answers);
        restart();
        assertEquals(List.of(PERMISSION), m_given);
        assertEquals(Optional.of(15), balance());
    }

    @Test
    void givesAfterARestartWhatACrashPrevented()
    {
        m_storage = new CompletableFuture<>();
        buy(10);
        assertEquals(List.of(), m_answers);

        m_storage = CompletableFuture.completedFuture(null);
        restart();
        restart();
        assertEquals(List.of(PERMISSION, PERMISSION), m_given);
        assertEquals(Optional.of(15), balance());
    }

    @Test
    void givesNothingWithoutPayment()
    {
        buy(26);
        restart();
        assertEquals(List.of(), m_given);
        assertEquals(Optional.of(25), balance());
    }

    @Test
    void ignoresAnotherPurchaseUntilTheFirstIsGiven()
    {
        m_storage = new CompletableFuture<>();
        buy(10);
        buy(10);
        assertEquals(Optional.of(15), balance());

        m_storage.complete(null);
        assertEquals(List.of("given"), m_answers);
        assertEquals(List.of(PERMISSION), m_given);
    }

    @Test
    void triesAgainAtTheNextStartWhenThePermissionIsNotStored()
    {
        m_storage = CompletableFuture.failedFuture(new IllegalStateException("The storage is down"));
        buy(10);
        assertEquals(List.of("tokens.paid", "tokens.late"), EconomyServer.read(m_anna));
        assertEquals(List.of(), m_answers);

        m_storage = CompletableFuture.completedFuture(null);
        restart();
        restart();
        assertEquals(List.of(PERMISSION, PERMISSION), m_given);
    }
}
