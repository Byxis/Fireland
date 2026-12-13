package fr.byxis.fireland.economy.token;

import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.core.persistence.RepositoryException;
import fr.byxis.fireland.economy.Reason;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.jetbrains.annotations.Nullable;

/**
 * The tokens of the players. The database decides, and answers a moment later on the main thread.
 * Call every method on the main thread.
 */
public class Tokens
{
    private final TokenRepository m_repository;
    private final Executor m_background;
    private final Executor m_mainThread;
    private final EventPublisher m_events;
    private final Logger m_logger;
    private final Map<UUID, Optional<Integer>> m_balances = new ConcurrentHashMap<>();
    private final Queue<TokenChange> m_waitingGifts = new ConcurrentLinkedQueue<>();

    /**
     * Create the service.
     *
     * @param _repository reads and writes the tokens
     * @param _background runs the tasks that use the database, one after the other
     * @param _mainThread runs the answers on the main thread
     * @param _events     announces the changes
     * @param _logger     where the failures are written
     */
    public Tokens(TokenRepository _repository, Executor _background, Executor _mainThread, EventPublisher _events,
            Logger _logger)
    {
        this.m_repository = _repository;
        this.m_background = _background;
        this.m_mainThread = _mainThread;
        this.m_events = _events;
        this.m_logger = _logger;
    }

    /**
     * Take tokens, only if the player has enough of them. Deliver what was bought in the answer, never before.
     *
     * @param _player   the player
     * @param _purchase what the player buys
     * @param _answer   receives the result
     */
    public void pay(UUID _player, Purchase _purchase, Consumer<PaymentResult> _answer)
    {
        TokenChange change = new TokenChange(_player, -_purchase.price(), _purchase.reason(), _purchase.detail(), null,
                _purchase.operation());
        change(change.amount(), () -> m_repository.pay(change), PaymentResult.Refused.NOT_ENOUGH, _answer);
    }

    /**
     * Give tokens. If the database does not answer, the gift waits for {@link #retryGifts()}.
     *
     * @param _player the player, connected or not
     * @param _amount the tokens, zero or more
     * @param _reason why the player receives them
     * @param _detail what they are for
     */
    public void give(UUID _player, int _amount, Reason _reason, String _detail)
    {
        if (_amount < 0)
        {
            throw new IllegalArgumentException("A gift cannot be negative: " + _amount);
        }
        if (_amount > 0)
        {
            deliver(new TokenChange(_player, _amount, _reason, _detail, null, "gift:" + UUID.randomUUID()));
        }
    }

    /**
     * Give back the tokens of an invoice. A second call for the same invoice does nothing.
     *
     * @param _player  the player
     * @param _amount  the tokens to give back
     * @param _invoice the number of the invoice
     */
    public void refund(UUID _player, int _amount, long _invoice)
    {
        deliver(new TokenChange(_player, _amount, Reason.REFUND, "#" + _invoice, null, "refund:" + _invoice));
    }

    /**
     * Try again the gifts that the database refused.
     */
    public void retryGifts()
    {
        for (int i = m_waitingGifts.size(); i > 0; i--)
        {
            deliver(m_waitingGifts.remove());
        }
    }

    /**
     * Count the gifts that the database refused.
     *
     * @return the number of gifts that wait
     */
    public int waitingGifts()
    {
        return m_waitingGifts.size();
    }

    /**
     * Add or take tokens for the staff.
     *
     * @param _player        the player, connected or not
     * @param _amount        the tokens, negative to take them
     * @param _author        the member of the staff, or null for the console
     * @param _mayBeNegative whether the balance may become negative
     * @param _answer        receives the result
     */
    public void adjust(UUID _player, int _amount, @Nullable UUID _author, boolean _mayBeNegative,
            Consumer<PaymentResult> _answer)
    {
        TokenChange change = new TokenChange(_player, _amount, Reason.STAFF, "", _author, null);
        boolean free = _mayBeNegative || _amount >= 0;
        change(_amount, () -> free ? m_repository.apply(change) : m_repository.pay(change),
                PaymentResult.Refused.NOT_ENOUGH, _answer);
    }

    /**
     * Give a new value to the balance for the staff.
     *
     * @param _player  the player, connected or not
     * @param _balance the new balance
     * @param _author  the member of the staff, or null for the console
     * @param _answer  receives the result
     */
    public void replaceBalance(UUID _player, int _balance, @Nullable UUID _author, Consumer<PaymentResult> _answer)
    {
        run(() -> m_repository.replaceBalance(_player, _balance, _author), invoice ->
        {
            invoice.ifPresent(written -> announce(written, written.amount()));
            _answer.accept(toResult(invoice, PaymentResult.Refused.UNCHANGED));
        }, () -> _answer.accept(PaymentResult.Refused.UNAVAILABLE));
    }

    /**
     * Start to remember the balance of a player, to show it.
     *
     * @param _player the player who connected
     */
    public void connect(UUID _player)
    {
        m_balances.put(_player, Optional.empty());
        run(() -> m_repository.findBalance(_player), balance -> remember(_player, balance), () ->
        {
        });
    }

    /**
     * Forget the balance of a player.
     *
     * @param _player the player who left
     */
    public void disconnect(UUID _player)
    {
        m_balances.remove(_player);
    }

    /**
     * Get the last known balance of a connected player. Use it to show it, never to accept a payment.
     *
     * @param _player the player
     * @return the balance, zero as long as it is not known
     */
    public int balance(UUID _player)
    {
        return m_balances.getOrDefault(_player, Optional.empty()).orElse(0);
    }

    /**
     * Read some of the invoices of a player.
     *
     * @param _player    the player, connected or not
     * @param _offset    how many invoices to skip
     * @param _size      how many invoices to read at most
     * @param _answer    receives the invoices
     * @param _onFailure runs if the database does not answer
     */
    public void findInvoices(UUID _player, int _offset, int _size, Consumer<InvoicePage> _answer, Runnable _onFailure)
    {
        run(() ->
        {
            List<Invoice> invoices = m_repository.findInvoices(_player, _offset, _size + 1);
            boolean hasNext = invoices.size() > _size;
            return new InvoicePage(m_repository.findBalance(_player),
                    hasNext ? invoices.subList(0, _size) : invoices, hasNext);
        }, _answer, _onFailure);
    }

    private void deliver(TokenChange _gift)
    {
        run(() -> m_repository.apply(_gift),
                invoice -> invoice.ifPresent(written -> announce(written, written.amount())), () ->
                {
                    m_waitingGifts.add(_gift);
                    m_logger.log(Level.SEVERE, "A gift waits for the database: {0}", _gift);
                });
    }

    private void change(int _amount, Supplier<Optional<Invoice>> _work, PaymentResult _refusal,
            Consumer<PaymentResult> _answer)
    {
        run(_work, invoice ->
        {
            invoice.ifPresent(written -> announce(written, _amount));
            _answer.accept(toResult(invoice, _refusal));
        }, () -> _answer.accept(PaymentResult.Refused.UNAVAILABLE));
    }

    private static PaymentResult toResult(Optional<Invoice> _invoice, PaymentResult _refusal)
    {
        return _invoice.<PaymentResult>map(PaymentResult.Paid::new).orElse(_refusal);
    }

    private void announce(Invoice _invoice, int _amount)
    {
        remember(_invoice.player(), _invoice.balanceAfter());
        m_events.publish(new TokensChangedEvent(_invoice.player(), _amount, _invoice.balanceAfter(),
                _invoice.reason()));
    }

    private void remember(UUID _player, int _balance)
    {
        m_balances.computeIfPresent(_player, (player, previous) -> Optional.of(_balance));
    }

    private <T> void run(Supplier<T> _work, Consumer<T> _answer, Runnable _onFailure)
    {
        m_background.execute(() ->
        {
            T result;
            try
            {
                result = _work.get();
            }
            catch (RepositoryException e)
            {
                m_logger.log(Level.SEVERE, "The tokens could not be read or changed", e);
                m_mainThread.execute(_onFailure);
                return;
            }
            m_mainThread.execute(() -> _answer.accept(result));
        });
    }
}
