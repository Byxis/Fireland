package fr.byxis.fireland.economy.token;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import fr.byxis.fireland.economy.Reason;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Read and write the tokens. The balance and its invoice always change in the same transaction.
 * Every method blocks, so call it off the main thread.
 */
public class TokenRepository
{
    /** The start of the operation that gives an invoice back. The number of the invoice follows. */
    static final String REFUND = "refund:";

    private static final String FAILURE = "Could not change the tokens of ";
    private static final String LOCK = "INSERT INTO economy_tokens (player, balance) VALUES (?, 0)"
            + " ON DUPLICATE KEY UPDATE balance = balance";
    private static final String READ_LOCKED = "SELECT balance FROM economy_tokens WHERE player = ? FOR UPDATE";
    private static final String READ = "SELECT balance FROM economy_tokens WHERE player = ?";
    private static final String WRITE = "UPDATE economy_tokens SET balance = ? WHERE player = ?";
    private static final String INSERT_INVOICE = "INSERT INTO economy_invoices"
            + " (player, amount, balance_after, reason, detail, author, operation, created_at, state)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String EXTEND_INVOICE = "UPDATE economy_invoices"
            + " SET amount = amount + ?, balance_after = ?, created_at = ? WHERE number = ?";
    private static final String FIND_BY_OPERATION = "SELECT * FROM economy_invoices WHERE operation = ?";
    private static final String FIND_BY_NUMBER = "SELECT * FROM economy_invoices WHERE number = ?";
    private static final String FIND_PENDING = "SELECT * FROM economy_invoices WHERE state = 'PENDING'"
            + " AND CONCAT('" + REFUND + "', number) NOT IN (SELECT operation FROM economy_invoices"
            + " WHERE operation IS NOT NULL) ORDER BY number FOR UPDATE";
    private static final String CONFIRM = "UPDATE economy_invoices SET state = 'CONFIRMED' WHERE state = 'PENDING'";
    private static final String CONFIRM_PLAYER = CONFIRM + " AND player = ?";
    private static final String CANCEL = "UPDATE economy_invoices SET state = 'CANCELLED' WHERE number = ?";
    private static final String TAKE_BACK = "UPDATE economy_tokens SET balance = balance - ? WHERE player = ?";
    private static final String FIND_BY_PLAYER = "SELECT * FROM economy_invoices WHERE player = ?"
            + " ORDER BY created_at DESC, number DESC LIMIT ? OFFSET ?";

    private final Database m_database;
    private final Clock m_clock;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     * @param _clock    gives the date of the invoices
     */
    public TokenRepository(Database _database, Clock _clock)
    {
        this.m_database = _database;
        this.m_clock = _clock;
    }

    /**
     * Change the balance only if it stays at zero or above. The payments of one operation go on the same invoice.
     *
     * @param _change the change
     * @param _state  whether a new invoice is final, or waits for the save of the world
     * @return the invoice, or empty if the player does not have enough tokens
     */
    public Optional<Invoice> pay(TokenChange _change, InvoiceState _state)
    {
        return Sql.inTransaction(m_database, FAILURE + _change.player(), connection ->
        {
            int balance = Math.addExact(lock(connection, _change.player()), _change.amount());
            if (balance < 0)
            {
                return Optional.empty();
            }
            Optional<Invoice> previous = findByOperation(connection, _change);
            return Optional.of(previous.isPresent()
                    ? extend(connection, previous.get(), _change, balance)
                    : write(connection, _change, balance, _state));
        });
    }

    /**
     * Change the balance, even below zero. An operation is applied only once.
     *
     * @param _change the change
     * @return the invoice, or empty if this operation was already applied
     */
    public Optional<Invoice> apply(TokenChange _change)
    {
        return apply(_change, InvoiceState.CONFIRMED);
    }

    /**
     * Change the balance like {@link #apply(TokenChange)}, but leave the invoice pending until the world is saved.
     *
     * @param _change the change
     * @return the invoice, or empty if this operation was already applied
     */
    public Optional<Invoice> applyPending(TokenChange _change)
    {
        return apply(_change, InvoiceState.PENDING);
    }

    /**
     * Make the pending invoices final.
     *
     * @param _numbers the invoices that must still wait
     */
    public void confirmAllExcept(List<Long> _numbers)
    {
        String sql = CONFIRM + " AND number <> ?".repeat(_numbers.size());
        Sql.inTransaction(m_database, "Could not confirm the invoices",
                connection -> Sql.update(connection, sql, _numbers.toArray()));
    }

    /**
     * Make the pending invoices of a player final.
     *
     * @param _player the player
     */
    public void confirm(UUID _player)
    {
        Sql.inTransaction(m_database, "Could not confirm the invoices of " + _player,
                connection -> Sql.update(connection, CONFIRM_PLAYER, _player.toString()));
    }

    /**
     * Cancel every pending invoice: take back the tokens that were given, even below zero, and give back the ones that were
     * paid. A payment that was already refunded is left as it is.
     *
     * @return the invoices as they were before
     */
    public List<Invoice> cancelPending()
    {
        return Sql.inTransaction(m_database, "Could not cancel the pending invoices", connection ->
        {
            List<Invoice> pending = Sql.query(connection, TokenRepository::read, FIND_PENDING);
            for (Invoice invoice : pending)
            {
                Sql.update(connection, TAKE_BACK, invoice.amount(), invoice.player().toString());
                Sql.update(connection, CANCEL, invoice.number());
            }
            return pending;
        });
    }

    private Optional<Invoice> apply(TokenChange _change, InvoiceState _state)
    {
        return Sql.inTransaction(m_database, FAILURE + _change.player(), connection ->
        {
            int balance = Math.addExact(lock(connection, _change.player()), _change.amount());
            return findByOperation(connection, _change).isPresent()
                    ? Optional.empty()
                    : Optional.of(write(connection, _change, balance, _state));
        });
    }

    /**
     * Give a new value to the balance.
     *
     * @param _player  the player
     * @param _balance the new balance
     * @param _author  the member of the staff who asked for it, or null for the console
     * @return the invoice, or empty if the balance already had this value
     */
    public Optional<Invoice> replaceBalance(UUID _player, int _balance, UUID _author)
    {
        return Sql.inTransaction(m_database, FAILURE + _player, connection ->
        {
            int difference = Math.subtractExact(_balance, lock(connection, _player));
            return difference == 0
                    ? Optional.empty()
                    : Optional.of(write(connection,
                            new TokenChange(_player, difference, Reason.STAFF, "", _author, null), _balance,
                            InvoiceState.CONFIRMED));
        });
    }

    /**
     * Read the balance of a player.
     *
     * @param _player the player
     * @return the balance, zero if the player never had tokens
     */
    public int findBalance(UUID _player)
    {
        return Sql.inTransaction(m_database, "Could not read the tokens of " + _player, connection ->
                Sql.query(connection, result -> result.getInt(1), READ, _player.toString())
                        .stream().findFirst().orElse(0));
    }

    /**
     * Read some of the invoices of a player.
     *
     * @param _player the player
     * @param _offset how many invoices to skip
     * @param _limit  how many invoices to return at most
     * @return the invoices, the newest first
     */
    public List<Invoice> findInvoices(UUID _player, int _offset, int _limit)
    {
        return Sql.inTransaction(m_database, "Could not read the invoices of " + _player, connection ->
                Sql.query(connection, TokenRepository::read, FIND_BY_PLAYER, _player.toString(), _limit, _offset));
    }

    private static int lock(Connection _connection, UUID _player) throws SQLException
    {
        Sql.update(_connection, LOCK, _player.toString());
        return Sql.query(_connection, result -> result.getInt(1), READ_LOCKED, _player.toString()).getFirst();
    }

    private static Optional<Invoice> findByOperation(Connection _connection, TokenChange _change) throws SQLException
    {
        return _change.operation() == null
                ? Optional.empty()
                : Sql.query(_connection, TokenRepository::read, FIND_BY_OPERATION, _change.operation())
                        .stream().findFirst();
    }

    private Invoice write(Connection _connection, TokenChange _change, int _balance, InvoiceState _state)
            throws SQLException
    {
        Sql.update(_connection, WRITE, _balance, _change.player().toString());
        Instant now = now();
        String author = _change.author() == null ? null : _change.author().toString();
        long number = Sql.insert(_connection, INSERT_INVOICE, _change.player().toString(), _change.amount(), _balance,
                _change.reason().name(), _change.detail(), author, _change.operation(), Sql.toStored(now),
                _state.name());
        return new Invoice(number, _change.player(), _change.amount(), _balance, _change.reason(), _change.detail(),
                _change.author(), now, _state);
    }

    private Invoice extend(Connection _connection, Invoice _invoice, TokenChange _change, int _balance)
            throws SQLException
    {
        Sql.update(_connection, WRITE, _balance, _change.player().toString());
        Sql.update(_connection, EXTEND_INVOICE, _change.amount(), _balance, Sql.toStored(now()), _invoice.number());
        return Sql.query(_connection, TokenRepository::read, FIND_BY_NUMBER, _invoice.number()).getFirst();
    }

    private Instant now()
    {
        return m_clock.instant().truncatedTo(ChronoUnit.SECONDS);
    }

    private static Invoice read(ResultSet _result) throws SQLException
    {
        String author = _result.getString("author");
        return new Invoice(_result.getLong("number"), UUID.fromString(_result.getString("player")),
                _result.getInt("amount"), _result.getObject("balance_after", Integer.class),
                Reason.valueOf(_result.getString("reason")), _result.getString("detail"),
                author == null ? null : UUID.fromString(author), Sql.readDate(_result, "created_at"),
                InvoiceState.valueOf(_result.getString("state")));
    }
}
