package fr.byxis.fireland.economy.token;

import fr.byxis.fireland.common.task.Background;
import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.economy.Reason;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.jetbrains.annotations.Nullable;

/**
 * The tokens of the players. The database decides, and answers a moment later on the main thread. What a connected player
 * wins in the game waits in memory and is saved with the world, like the quest that gave it. A payment can also wait for the
 * world, when what it buys does.
 * Call every method on the main thread.
 */
public class Tokens
{
    private final TokenRepository m_repository;
    private final Background m_background;
    private final EventPublisher m_events;
    private final Logger m_logger;
    private final Set<AtomicLong> m_undelivered = new HashSet<>();
    private final Map<UUID, Optional<Integer>> m_balances = new ConcurrentHashMap<>();
    private final Queue<TokenChange> m_waitingGifts = new ConcurrentLinkedQueue<>();
    private final Set<TokenChange> m_unsaved = new LinkedHashSet<>();
    private final Set<TokenChange> m_unannounced = new LinkedHashSet<>();

    /**
     * Create the service.
     *
     * @param _repository reads and writes the tokens
     * @param _background runs what uses the database
     * @param _events     announces the changes
     * @param _logger     where the failures are written
     */
    public Tokens(TokenRepository _repository, Background _background, EventPublisher _events, Logger _logger)
    {
        this.m_repository = _repository;
        this.m_background = _background;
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
        InvoiceState state = _purchase.isPending() ? InvoiceState.PENDING : InvoiceState.CONFIRMED;
        AtomicLong number = new AtomicLong();
        m_undelivered.add(number);
        change(change, () ->
        {
            Optional<Invoice> invoice = m_repository.pay(change, state);
            invoice.ifPresent(written -> number.set(written.number()));
            return invoice;
        }, PaymentResult.Refused.NOT_ENOUGH, result ->
        {
            m_undelivered.remove(number);
            _answer.accept(result);
        });
    }

    /**
     * Give tokens won in the game. They are written with the next save of the world, or before the next change that the
     * database must accept, and then a crash cancels their invoice.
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
        if (_amount == 0)
        {
            return;
        }
        TokenChange gift = new TokenChange(_player, _amount, _reason, _detail, null, "gift:" + UUID.randomUUID());
        m_unsaved.add(gift);
        if (m_balances.containsKey(_player))
        {
            m_unannounced.add(gift);
            announceGifts(_player);
        }
    }

    /**
     * Save every gift that waits, and confirm the invoices. A payment whose purchase is not delivered yet waits for the next
     * save. The work is done off the main thread.
     */
    public void saveAll()
    {
        List.copyOf(m_unsaved).forEach(gift -> write(gift, m_repository::apply));
        List<AtomicLong> undelivered = List.copyOf(m_undelivered);
        confirm(() -> m_repository.confirmAllExcept(undelivered.stream().map(AtomicLong::get).toList()));
    }

    /**
     * Save the gifts of one player, and confirm their invoices. The work is done off the main thread.
     *
     * @param _uuid the player
     */
    public void save(UUID _uuid)
    {
        giftsOf(_uuid, m_unsaved).forEach(gift -> write(gift, m_repository::apply));
        confirm(() -> m_repository.confirm(_uuid));
    }

    /**
     * Undo the gifts and the payments whose invoice was not saved with the world, because a crash undid what they were for.
     * Call it when the server starts, before the first player joins.
     */
    public void cancelPending()
    {
        m_repository.cancelPending().forEach(invoice ->
                m_logger.log(Level.WARNING, "The server crashed before this invoice was saved with the world,"
                        + " so it is cancelled: {0}", invoice));
    }

    /**
     * Count the gifts that wait for the save of the world.
     *
     * @return the number of gifts
     */
    public int countUnsaved()
    {
        return m_unsaved.size();
    }

    private void writeEarly(UUID _player)
    {
        giftsOf(_player, m_unsaved).forEach(gift -> write(gift, m_repository::applyPending));
    }

    private static List<TokenChange> giftsOf(UUID _player, Set<TokenChange> _gifts)
    {
        return _gifts.stream().filter(gift -> gift.player().equals(_player)).toList();
    }

    private void confirm(Runnable _work)
    {
        m_background.run(() ->
        {
            _work.run();
            return true;
        }, done ->
        {
        }, () -> m_logger.severe("The last invoices are not confirmed yet"));
    }

    private void write(TokenChange _gift, Function<TokenChange, Optional<Invoice>> _writer)
    {
        m_background.run(() -> _writer.apply(_gift), invoice ->
        {
            m_unsaved.remove(_gift);
            invoice.ifPresent(written -> remember(written.player(), written.balanceAfter()));
        }, () -> m_logger.log(Level.SEVERE, "A gift is not saved yet: {0}", _gift));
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
        deliver(new TokenChange(_player, _amount, Reason.REFUND, "#" + _invoice, null,
                TokenRepository.REFUND + _invoice));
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
        change(change, () -> free ? m_repository.apply(change) : m_repository.pay(change, InvoiceState.CONFIRMED),
                PaymentResult.Refused.NOT_ENOUGH, _answer);
    }

    /**
     * Give a new value to the balance for the staff. What the player won before is final, so a crash does not change the
     * new balance.
     *
     * @param _player  the player, connected or not
     * @param _balance the new balance
     * @param _author  the member of the staff, or null for the console
     * @param _answer  receives the result
     */
    public void replaceBalance(UUID _player, int _balance, @Nullable UUID _author, Consumer<PaymentResult> _answer)
    {
        save(_player);
        m_background.run(() -> m_repository.replaceBalance(_player, _balance, _author), invoice ->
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
        readBalance(_player);
    }

    /**
     * Read again the balances that the database did not give.
     */
    public void retryReads()
    {
        m_balances.forEach((player, balance) ->
        {
            if (balance.isEmpty())
            {
                readBalance(player);
            }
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
     * @return the balance, or empty as long as the database did not answer
     */
    public Optional<Integer> balance(UUID _player)
    {
        return m_balances.getOrDefault(_player, Optional.empty()).map(balance -> balance + unsavedAmount(_player));
    }

    private int unsavedAmount(UUID _player)
    {
        return giftsOf(_player, m_unsaved).stream().mapToInt(TokenChange::amount).sum();
    }

    /**
     * Read some of the invoices of a player. The gifts that wait are written first, so they have their invoice.
     *
     * @param _player    the player, connected or not
     * @param _offset    how many invoices to skip
     * @param _size      how many invoices to read at most
     * @param _answer    receives the invoices
     * @param _onFailure runs if the database does not answer
     */
    public void findInvoices(UUID _player, int _offset, int _size, Consumer<InvoicePage> _answer, Runnable _onFailure)
    {
        writeEarly(_player);
        m_background.run(() ->
        {
            List<Invoice> invoices = m_repository.findInvoices(_player, _offset, _size + 1);
            boolean hasNext = invoices.size() > _size;
            return new InvoicePage(m_repository.findBalance(_player),
                    hasNext ? invoices.subList(0, _size) : invoices, hasNext);
        }, _answer, _onFailure);
    }

    private void readBalance(UUID _player)
    {
        m_background.run(() -> m_repository.findBalance(_player), balance -> remember(_player, balance),
                () -> m_logger.log(Level.WARNING, "The balance of {0} is not known yet", _player));
    }

    private void deliver(TokenChange _gift)
    {
        m_background.run(() -> m_repository.apply(_gift),
                invoice -> invoice.ifPresent(written -> announce(written, written.amount())), () ->
                {
                    m_waitingGifts.add(_gift);
                    m_logger.log(Level.SEVERE, "A gift waits for the database: {0}", _gift);
                });
    }

    private void change(TokenChange _change, Supplier<Optional<Invoice>> _work, PaymentResult _refusal,
            Consumer<PaymentResult> _answer)
    {
        writeEarly(_change.player());
        m_background.run(_work, invoice ->
        {
            invoice.ifPresent(written -> announce(written, _change.amount()));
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
        m_events.publish(new TokensChangedEvent(_invoice.player(), _amount,
                _invoice.balanceAfter() + unsavedAmount(_invoice.player()), _invoice.reason()));
    }

    private void remember(UUID _player, int _balance)
    {
        m_balances.computeIfPresent(_player, (player, previous) -> Optional.of(_balance));
        announceGifts(_player);
    }

    /**
     * Announce the gifts that waited for the balance of the player, which is only known a moment after the connection.
     *
     * @param _player the player
     */
    private void announceGifts(UUID _player)
    {
        balance(_player).ifPresent(balance ->
        {
            List<TokenChange> gifts = giftsOf(_player, m_unannounced);
            gifts.forEach(m_unannounced::remove);
            gifts.forEach(gift ->
                    m_events.publish(new TokensChangedEvent(_player, gift.amount(), balance, gift.reason())));
        });
    }
}
