package fr.byxis.fireland.economy.token;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.persistence.RepositoryException;
import fr.byxis.fireland.economy.EconomyDatabase;
import fr.byxis.fireland.economy.Reason;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TokenRepositoryTest
{
    private static final Instant NOW = Instant.parse("2026-12-13T12:00:00Z");
    private static final UUID ANNA = UUID.randomUUID();
    private static final UUID BEN = UUID.randomUUID();
    private static final UUID ADMIN = UUID.randomUUID();

    private EconomyDatabase m_database;
    private TokenRepository m_repository;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = new EconomyDatabase();
        m_repository = new TokenRepository(m_database.get(), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    private static TokenChange change(UUID _player, int _amount, String _operation)
    {
        return new TokenChange(_player, _amount, Reason.SKIN, "AK-47", null, _operation);
    }

    private List<Integer> amounts(int _offset)
    {
        return m_repository.findInvoices(ANNA, _offset, 2).stream().map(Invoice::amount).toList();
    }

    @Test
    void startsWithNothing()
    {
        assertEquals(0, m_repository.findBalance(ANNA));
        assertEquals(List.of(), m_repository.findInvoices(ANNA, 0, 10));
    }

    @Test
    void writesAnInvoiceForEachPayment()
    {
        m_repository.apply(change(ANNA, 300, null));
        Invoice invoice = m_repository.pay(change(ANNA, -200, null), InvoiceState.CONFIRMED).orElseThrow();

        assertEquals(100, m_repository.findBalance(ANNA));
        assertEquals(new Invoice(2, ANNA, -200, 100, Reason.SKIN, "AK-47", null, NOW, InvoiceState.CONFIRMED), invoice);
        assertEquals(invoice, m_repository.findInvoices(ANNA, 0, 10).getFirst());
    }

    @Test
    void acceptsTheExactPriceAndRefusesOneTokenMore()
    {
        m_repository.apply(change(ANNA, 100, null));

        assertEquals(Optional.empty(), m_repository.pay(change(ANNA, -101, null), InvoiceState.CONFIRMED));
        assertEquals(100, m_repository.findBalance(ANNA));
        assertEquals(1, m_repository.findInvoices(ANNA, 0, 10).size());
        assertTrue(m_repository.pay(change(ANNA, -100, null), InvoiceState.CONFIRMED).isPresent());
        assertEquals(0, m_repository.findBalance(ANNA));
    }

    @Test
    void neverGoesBelowZeroWithFiftyPaymentsAtTheSameTime() throws Exception
    {
        m_repository.apply(change(ANNA, 20, null));
        Callable<Optional<Invoice>> payment = () -> m_repository.pay(change(ANNA, -1, null), InvoiceState.CONFIRMED);
        int accepted = 0;
        try (ExecutorService threads = Executors.newFixedThreadPool(25))
        {
            for (Future<Optional<Invoice>> result : threads.invokeAll(Stream.generate(() -> payment).limit(50).toList()))
            {
                accepted += result.get().isPresent() ? 1 : 0;
            }
        }

        assertEquals(20, accepted);
        assertEquals(0, m_repository.findBalance(ANNA));
        assertEquals(21, m_repository.findInvoices(ANNA, 0, 100).size());
    }

    @Test
    void refusesABalanceThatIsTooHigh()
    {
        m_repository.apply(change(ANNA, Integer.MAX_VALUE, null));

        assertThrows(ArithmeticException.class, () -> m_repository.apply(change(ANNA, 1, null)));
        assertEquals(Integer.MAX_VALUE, m_repository.findBalance(ANNA));
        assertEquals(1, m_repository.findInvoices(ANNA, 0, 10).size());
    }

    @Test
    void keepsTheTokensWhenTheInvoiceCannotBeWritten() throws SQLException
    {
        m_repository.apply(change(ANNA, 50, null));
        m_database.hide("economy_invoices");

        assertThrows(RepositoryException.class, () -> m_repository.pay(change(ANNA, -10, null), InvoiceState.CONFIRMED));
        assertThrows(RepositoryException.class, () -> m_repository.apply(change(ANNA, 10, null)));

        m_database.show("economy_invoices");
        assertEquals(50, m_repository.findBalance(ANNA));
    }

    @Test
    void groupsThePaymentsOfOneOperationOnOneInvoice()
    {
        m_repository.apply(change(ANNA, 2, null));
        long number = m_repository.pay(change(ANNA, -1, "craft"), InvoiceState.CONFIRMED).orElseThrow().number();
        Invoice second = m_repository.pay(change(ANNA, -1, "craft"), InvoiceState.CONFIRMED).orElseThrow();

        assertEquals(new Invoice(number, ANNA, -2, 0, Reason.SKIN, "AK-47", null, NOW, InvoiceState.CONFIRMED), second);
        assertEquals(Optional.empty(), m_repository.pay(change(ANNA, -1, "craft"), InvoiceState.CONFIRMED));
        assertEquals(List.of(second), m_repository.findInvoices(ANNA, 0, 1));
        assertEquals(2, m_repository.findInvoices(ANNA, 0, 10).size());
    }

    @Test
    void appliesAnOperationOnlyOnce()
    {
        Invoice first = m_repository.apply(change(ANNA, 5, "gift")).orElseThrow();

        assertEquals(5, first.amount());
        assertEquals(Optional.empty(), m_repository.apply(change(ANNA, 5, "gift")));
        assertEquals(5, m_repository.findBalance(ANNA));
    }

    @Test
    void letsTheStaffGoBelowZeroAndKeepsTheirName()
    {
        Invoice invoice = m_repository.apply(new TokenChange(ANNA, -30, Reason.STAFF, "", ADMIN, null)).orElseThrow();

        assertEquals(-30, m_repository.findBalance(ANNA));
        assertEquals(ADMIN, invoice.author());
        assertEquals(Optional.empty(), m_repository.pay(change(ANNA, -1, null), InvoiceState.CONFIRMED));
    }

    @Test
    void replacesTheBalance()
    {
        m_repository.apply(change(ANNA, 30, null));

        assertEquals(-20, m_repository.replaceBalance(ANNA, 10, ADMIN).orElseThrow().amount());
        assertEquals(Optional.empty(), m_repository.replaceBalance(ANNA, 10, ADMIN));
        assertEquals(10, m_repository.findBalance(ANNA));
    }

    @Test
    void separatesThePlayersAndThePages()
    {
        m_repository.apply(change(BEN, 7, null));
        for (int i = 1; i <= 5; i++)
        {
            m_repository.apply(change(ANNA, i, null));
        }

        assertEquals(List.of(5, 4), amounts(0));
        assertEquals(List.of(3, 2), amounts(2));
        assertEquals(List.of(1), amounts(4));
        assertEquals(7, m_repository.findBalance(BEN));
    }

    private List<InvoiceState> states(UUID _player)
    {
        return m_repository.findInvoices(_player, 0, 10).stream().map(Invoice::state).toList();
    }

    @Test
    void cancelsOnlyThePendingInvoices()
    {
        m_repository.apply(change(ANNA, 1, "saved"));
        m_repository.applyPending(change(ANNA, 5, "won"));
        m_repository.pay(change(ANNA, -6, null), InvoiceState.CONFIRMED);
        m_repository.applyPending(change(BEN, 3, "other"));
        m_repository.confirm(BEN);

        assertEquals(List.of(5), m_repository.cancelPending().stream().map(Invoice::amount).toList());
        assertEquals(List.of(), m_repository.cancelPending());
        assertEquals(-5, m_repository.findBalance(ANNA));
        assertEquals(3, m_repository.findBalance(BEN));
        assertEquals(List.of(InvoiceState.CONFIRMED, InvoiceState.CANCELLED, InvoiceState.CONFIRMED), states(ANNA));
    }

    @Test
    void cancelsNothingThatIsConfirmed()
    {
        m_repository.applyPending(change(ANNA, 5, "won"));
        m_repository.applyPending(change(BEN, 3, "other"));
        m_repository.confirmAllExcept(List.of());

        assertEquals(List.of(), m_repository.cancelPending());
        assertEquals(List.of(InvoiceState.CONFIRMED), states(ANNA));
        assertEquals(5, m_repository.findBalance(ANNA));
    }
}
