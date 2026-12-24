package fr.byxis.fireland.economy.token;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.byxis.fireland.common.task.Background;
import fr.byxis.fireland.core.event.RecordingEventPublisher;
import fr.byxis.fireland.economy.EconomyDatabase;
import fr.byxis.fireland.economy.Reason;
import java.sql.SQLException;
import java.time.Clock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TokensTest
{
    private static final UUID ANNA = UUID.randomUUID();
    private static final UUID ADMIN = UUID.randomUUID();

    private final RecordingEventPublisher m_events = new RecordingEventPublisher();
    private final List<PaymentResult> m_results = new ArrayList<>();
    private final Deque<Runnable> m_background = new ArrayDeque<>();
    private EconomyDatabase m_database;
    private TokenRepository m_repository;
    private Tokens m_tokens;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = new EconomyDatabase();
        m_repository = new TokenRepository(m_database.get(), Clock.systemUTC());
        m_tokens = new Tokens(m_repository,
                new Background(m_background::add, Runnable::run, Logger.getLogger("test")), m_events,
                Logger.getLogger("test"));
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    private void runBackground()
    {
        while (!m_background.isEmpty())
        {
            m_background.poll().run();
        }
    }

    private Invoice paidInvoice(PaymentResult _result)
    {
        return assertInstanceOf(PaymentResult.Paid.class, _result).invoice();
    }

    private List<String> events()
    {
        return m_events.events().stream().map(TokensChangedEvent.class::cast)
                .map(event -> event.getAmount() + " " + event.getBalance() + " " + event.getReason()).toList();
    }

    @Test
    void answersAndAnnouncesAfterThePayment()
    {
        m_tokens.give(ANNA, 100, Reason.QUEST, "");
        m_tokens.pay(ANNA, Purchase.of(60, Reason.SKIN, "AK-47"), m_results::add);
        assertEquals(List.of(), m_results);

        runBackground();
        assertEquals(40, paidInvoice(m_results.getFirst()).balanceAfter());
        assertEquals(List.of("-60 40 SKIN"), events());
    }

    @Test
    void announcesOnlyTheLastPaymentOfAGroup()
    {
        Purchase speedUp = Purchase.of(1, Reason.WORKSHOP, "Colt").groupedAs("craft");
        m_tokens.give(ANNA, 10, Reason.QUEST, "");
        m_tokens.pay(ANNA, speedUp, m_results::add);
        m_tokens.pay(ANNA, speedUp, m_results::add);
        runBackground();

        assertEquals(List.of("-1 9 WORKSHOP", "-1 8 WORKSHOP"), events());
        assertEquals(-2, paidInvoice(m_results.getLast()).amount());
    }

    @Test
    void refusesWithoutAnyEvent() throws SQLException
    {
        m_tokens.pay(ANNA, Purchase.of(1, Reason.SKIN, ""), m_results::add);
        runBackground();
        m_repository.apply(new TokenChange(ANNA, 1, Reason.QUEST, "", null, null));
        m_database.hide("economy_invoices");
        m_tokens.pay(ANNA, Purchase.of(1, Reason.SKIN, "").groupedAs("a"), m_results::add);
        runBackground();

        assertEquals(List.of(PaymentResult.Refused.NOT_ENOUGH, PaymentResult.Refused.UNAVAILABLE), m_results);
        assertEquals(List.of(), events());
    }

    private void connect()
    {
        m_tokens.connect(ANNA);
        runBackground();
    }

    @Test
    void savesWhatAPlayerWinsWithTheWorld()
    {
        connect();
        m_tokens.give(ANNA, 5, Reason.QUEST, "");
        m_tokens.give(ANNA, 2, Reason.LEVEL, "3");
        runBackground();
        assertEquals(List.of("5 5 QUEST", "2 7 LEVEL"), events());
        assertEquals(Optional.of(7), m_tokens.balance(ANNA));
        assertEquals(0, m_repository.findBalance(ANNA));

        m_tokens.saveAll();
        m_tokens.saveAll();
        runBackground();
        assertEquals(7, m_repository.findBalance(ANNA));
        assertEquals(Optional.of(7), m_tokens.balance(ANNA));
        assertEquals(0, m_tokens.countUnsaved());
        assertEquals(2, events().size());
    }

    @Test
    void savesWithTheWorldWhatAPlayerWinsBeforeTheBalanceIsKnown()
    {
        m_repository.apply(new TokenChange(ANNA, 8, Reason.QUEST, "", null, null));
        m_tokens.connect(ANNA);
        m_tokens.give(ANNA, 5, Reason.QUEST, "bonus");
        assertEquals(List.of(), events());
        runBackground();

        assertEquals(8, m_repository.findBalance(ANNA));
        assertEquals(Optional.of(13), m_tokens.balance(ANNA));
        assertEquals(List.of("5 13 QUEST"), events());

        m_tokens.saveAll();
        runBackground();
        assertEquals(13, m_repository.findBalance(ANNA));
        assertEquals(1, events().size());
    }

    @Test
    void announcesOnceAGiftThatWasSavedBeforeTheBalanceIsKnown() throws SQLException
    {
        m_database.hide("economy_tokens");
        m_tokens.connect(ANNA);
        m_tokens.give(ANNA, 5, Reason.QUEST, "");
        m_tokens.give(ANNA, 2, Reason.LEVEL, "");
        runBackground();
        assertEquals(List.of(), events());

        m_database.show("economy_tokens");
        m_tokens.saveAll();
        m_tokens.retryReads();
        runBackground();
        assertEquals(List.of("5 7 QUEST", "2 7 LEVEL"), events());
        assertEquals(Optional.of(7), m_tokens.balance(ANNA));
    }

    @Test
    void keepsTheGiftOfAnAbsentPlayerForTheWorld()
    {
        m_tokens.give(ANNA, 5, Reason.ZONE, "");
        runBackground();
        assertEquals(0, m_repository.findBalance(ANNA));

        m_tokens.saveAll();
        runBackground();
        assertEquals(5, m_repository.findBalance(ANNA));
        assertEquals(List.of(), events());
    }

    @Test
    void savesWhatAPlayerWonWhenTheyLeave()
    {
        connect();
        m_tokens.give(ANNA, 5, Reason.QUEST, "");
        m_tokens.save(ADMIN);
        runBackground();
        assertEquals(1, m_tokens.countUnsaved());

        m_tokens.disconnect(ANNA);
        m_tokens.save(ANNA);
        connect();
        assertEquals(5, m_repository.findBalance(ANNA));
        assertEquals(Optional.of(5), m_tokens.balance(ANNA));
    }

    @Test
    void acceptsAPaymentWithTokensThatAreNotSavedYet()
    {
        connect();
        m_tokens.give(ANNA, 5, Reason.QUEST, "");
        m_tokens.pay(ANNA, Purchase.of(4, Reason.SKIN, ""), m_results::add);
        m_tokens.pay(ANNA, Purchase.of(4, Reason.SKIN, ""), m_results::add);
        runBackground();

        assertEquals(1, paidInvoice(m_results.getFirst()).balanceAfter());
        assertEquals(PaymentResult.Refused.NOT_ENOUGH, m_results.getLast());
        assertEquals(Optional.of(1), m_tokens.balance(ANNA));
    }

    @Test
    void countsWhatWasWonDuringAPayment()
    {
        connect();
        m_tokens.give(ANNA, 5, Reason.QUEST, "");
        m_tokens.pay(ANNA, Purchase.of(4, Reason.SKIN, ""), m_results::add);
        m_tokens.give(ANNA, 10, Reason.QUEST, "");
        runBackground();

        assertEquals(List.of("5 5 QUEST", "10 15 QUEST", "-4 11 SKIN"), events());
        assertEquals(Optional.of(11), m_tokens.balance(ANNA));
    }

    @Test
    void replacesTheWholeBalanceWithTheUnsavedTokens()
    {
        connect();
        m_tokens.give(ANNA, 5, Reason.QUEST, "");
        m_tokens.replaceBalance(ANNA, 2, ADMIN, m_results::add);
        runBackground();
        m_tokens.saveAll();
        runBackground();

        assertEquals(-3, paidInvoice(m_results.getFirst()).amount());
        assertEquals(2, m_repository.findBalance(ANNA));
    }

    @Test
    void keepsTheUnsavedTokensWhileTheDatabaseIsDown() throws SQLException
    {
        connect();
        m_tokens.give(ANNA, 5, Reason.QUEST, "");
        m_database.hide("economy_invoices");
        m_tokens.saveAll();
        runBackground();
        assertEquals(1, m_tokens.countUnsaved());
        assertEquals(Optional.of(5), m_tokens.balance(ANNA));

        m_database.show("economy_invoices");
        m_tokens.saveAll();
        runBackground();
        assertEquals(5, m_repository.findBalance(ANNA));
    }

    private void winAndSpend()
    {
        connect();
        m_tokens.give(ANNA, 5, Reason.QUEST, "");
        m_tokens.pay(ANNA, Purchase.of(4, Reason.SKIN, ""), m_results::add);
        runBackground();
    }

    @Test
    void takesBackAfterACrashWhatWasWonAndSpent()
    {
        winAndSpend();
        m_tokens.cancelPending();

        assertEquals(-4, m_repository.findBalance(ANNA));
        assertEquals(List.of(InvoiceState.CONFIRMED, InvoiceState.CANCELLED),
                m_repository.findInvoices(ANNA, 0, 10).stream().map(Invoice::state).toList());
    }

    @Test
    void keepsWhatWasWonAndSpentOnceTheWorldIsSaved()
    {
        winAndSpend();
        m_tokens.saveAll();
        runBackground();
        m_tokens.cancelPending();
        assertEquals(1, m_repository.findBalance(ANNA));
    }

    @Test
    void keepsWhatWasWonAndSpentByAPlayerWhoLeft()
    {
        winAndSpend();
        m_tokens.save(ANNA);
        runBackground();
        m_tokens.cancelPending();
        assertEquals(1, m_repository.findBalance(ANNA));
    }

    @Test
    void keepsTheBalanceChosenByTheStaffAfterACrash()
    {
        winAndSpend();
        m_tokens.replaceBalance(ANNA, 2, ADMIN, m_results::add);
        runBackground();
        m_tokens.cancelPending();
        assertEquals(2, m_repository.findBalance(ANNA));
    }

    private long payPending()
    {
        m_repository.apply(new TokenChange(ANNA, 300, Reason.STAFF, "", null, null));
        m_tokens.pay(ANNA, Purchase.of(250, Reason.BUNKER, "").savedWithWorld(), m_results::add);
        runBackground();
        assertEquals(50, m_repository.findBalance(ANNA));
        return paidInvoice(m_results.getLast()).number();
    }

    @Test
    void givesBackAfterACrashAPaymentThatWaitedForTheWorld()
    {
        payPending();
        m_tokens.cancelPending();
        assertEquals(300, m_repository.findBalance(ANNA));
    }

    @Test
    void keepsAPaymentOnceTheWorldIsSaved()
    {
        payPending();
        m_tokens.saveAll();
        runBackground();
        m_tokens.cancelPending();
        assertEquals(50, m_repository.findBalance(ANNA));
    }

    @Test
    void waitsForTheNextSaveWhenThePaymentIsNotDeliveredYet()
    {
        m_repository.apply(new TokenChange(ANNA, 300, Reason.STAFF, "", null, null));
        m_tokens.pay(ANNA, Purchase.of(250, Reason.NATION, "").savedWithWorld(), m_results::add);
        m_tokens.saveAll();
        runBackground();
        m_tokens.cancelPending();
        assertEquals(300, m_repository.findBalance(ANNA));
    }

    @Test
    void neverGivesBackTwiceAPaymentThatWasRefunded()
    {
        long invoice = payPending();
        m_tokens.refund(ANNA, 250, invoice);
        runBackground();
        m_tokens.cancelPending();
        assertEquals(300, m_repository.findBalance(ANNA));
    }

    @Test
    void refusesASharedInvoiceThatWaitsForTheWorld()
    {
        Purchase shared = Purchase.of(1, Reason.WORKSHOP, "").groupedAs("craft");
        assertThrows(IllegalArgumentException.class, shared::savedWithWorld);
    }

    @Test
    void refusesAnAmountThatIsNotPositive()
    {
        assertThrows(IllegalArgumentException.class, () -> Purchase.of(0, Reason.SKIN, ""));
        assertThrows(IllegalArgumentException.class, () -> m_tokens.give(ANNA, -1, Reason.QUEST, ""));
    }

    @Test
    void triesARefundAgainUntilTheDatabaseAnswers() throws SQLException
    {
        m_database.hide("economy_invoices");
        m_tokens.refund(ANNA, 5, 1);
        runBackground();
        m_tokens.retryGifts();
        runBackground();
        assertEquals(1, m_tokens.waitingGifts());

        m_database.show("economy_invoices");
        m_tokens.retryGifts();
        runBackground();
        m_tokens.retryGifts();
        runBackground();
        assertEquals(0, m_tokens.waitingGifts());
        assertEquals(5, m_repository.findBalance(ANNA));
        assertEquals(List.of("5 5 REFUND"), events());
    }

    @Test
    void givesBackOnlyOnce()
    {
        m_tokens.give(ANNA, 10, Reason.QUEST, "");
        m_tokens.pay(ANNA, Purchase.of(10, Reason.BOOSTER, ""), m_results::add);
        runBackground();
        long number = paidInvoice(m_results.getFirst()).number();

        m_tokens.refund(ANNA, 10, number);
        m_tokens.refund(ANNA, 10, number);
        runBackground();
        assertEquals(10, m_repository.findBalance(ANNA));
        assertEquals(List.of("-10 0 BOOSTER", "10 10 REFUND"), events());
    }

    @Test
    void asksBeforeTheStaffGoesBelowZero()
    {
        m_tokens.adjust(ANNA, -10, ADMIN, false, m_results::add);
        runBackground();
        assertEquals(List.of(PaymentResult.Refused.NOT_ENOUGH), m_results);

        m_tokens.adjust(ANNA, -10, ADMIN, true, m_results::add);
        m_tokens.replaceBalance(ANNA, 25, ADMIN, m_results::add);
        m_tokens.replaceBalance(ANNA, 25, ADMIN, m_results::add);
        runBackground();
        assertEquals(List.of("-10 -10 STAFF", "35 25 STAFF"), events());
        assertEquals(PaymentResult.Refused.UNCHANGED, m_results.getLast());
    }

    @Test
    void doesNotKnowTheBalanceUntilTheDatabaseAnswers() throws SQLException
    {
        m_repository.apply(new TokenChange(ANNA, 8, Reason.QUEST, "", null, null));
        m_database.hide("economy_tokens");
        m_tokens.connect(ANNA);
        runBackground();
        assertEquals(Optional.empty(), m_tokens.balance(ANNA));

        m_database.show("economy_tokens");
        m_tokens.retryReads();
        runBackground();
        assertEquals(Optional.of(8), m_tokens.balance(ANNA));
    }

    @Test
    void remembersTheBalanceOfTheConnectedPlayers()
    {
        m_repository.apply(new TokenChange(ANNA, 8, Reason.QUEST, "", null, null));
        m_tokens.connect(ANNA);
        assertEquals(Optional.empty(), m_tokens.balance(ANNA));
        runBackground();
        assertEquals(Optional.of(8), m_tokens.balance(ANNA));

        m_tokens.give(ANNA, 2, Reason.QUEST, "");
        runBackground();
        assertEquals(Optional.of(10), m_tokens.balance(ANNA));

        m_tokens.disconnect(ANNA);
        m_tokens.give(ANNA, 2, Reason.QUEST, "");
        runBackground();
        assertEquals(Optional.empty(), m_tokens.balance(ANNA));
    }

    @Test
    void readsTheInvoicesOfAnyPlayer() throws SQLException
    {
        List<InvoicePage> pages = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        m_tokens.give(ANNA, 3, Reason.QUEST, "");
        m_tokens.findInvoices(ANNA, 0, 1, pages::add, () -> failures.add("failed"));
        m_tokens.give(ANNA, 4, Reason.QUEST, "");
        m_tokens.findInvoices(ANNA, 0, 1, pages::add, () -> failures.add("failed"));
        m_tokens.findInvoices(ANNA, 1, 1, pages::add, () -> failures.add("failed"));
        runBackground();

        assertEquals(List.of(false, true, false), pages.stream().map(InvoicePage::hasNext).toList());
        assertEquals(List.of(3, 7, 7), pages.stream().map(InvoicePage::balance).toList());
        assertEquals(3, pages.getLast().invoices().getFirst().amount());
        assertEquals(List.of(), failures);

        m_database.hide("economy_invoices");
        m_tokens.findInvoices(ANNA, 0, 1, pages::add, () -> failures.add("failed"));
        runBackground();
        assertEquals(List.of("failed"), failures);
    }
}
