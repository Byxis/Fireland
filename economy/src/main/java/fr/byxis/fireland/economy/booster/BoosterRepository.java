package fr.byxis.fireland.economy.booster;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/**
 * Read and write the boosters. Every method blocks, so call it off the main thread, except when the server starts.
 */
public class BoosterRepository
{
    private static final String FIND_OPEN = "SELECT * FROM economy_boosters WHERE state IN ('WAITING', 'ACTIVE')";
    private static final String INSERT = "INSERT INTO economy_boosters"
            + " (buyer, level, hours, price, invoice, follows, state, bought_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String UPDATE = "UPDATE economy_boosters SET state = ?, started_at = ?, ends_at = ?"
            + " WHERE id = ?";
    private static final String FIND_LOST_PAYMENTS = "SELECT player, -amount AS tokens, number FROM economy_invoices"
            + " WHERE reason = 'BOOSTER' AND amount < 0 AND state = 'CONFIRMED'"
            + " AND number NOT IN (SELECT invoice FROM economy_boosters"
            + " WHERE invoice IS NOT NULL AND state <> 'CANCELLED')"
            + " AND CONCAT('refund:', number) NOT IN (SELECT operation FROM economy_invoices"
            + " WHERE operation IS NOT NULL)";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     */
    public BoosterRepository(Database _database)
    {
        this.m_database = _database;
    }

    /**
     * Read the active booster and the ones that wait.
     *
     * @return the boosters, in no particular order
     */
    public List<Booster> findOpen()
    {
        return Sql.inTransaction(m_database, "Could not read the boosters", connection ->
                Sql.query(connection, BoosterRepository::read, FIND_OPEN));
    }

    /**
     * Find the payments that a crash separated from their booster, or from the refund of a cancelled one.
     *
     * @return the payments to give back
     */
    public List<LostPayment> findLostPayments()
    {
        return Sql.inTransaction(m_database, "Could not read the payments without booster", connection ->
                Sql.query(connection, result -> new LostPayment(UUID.fromString(result.getString("player")),
                        result.getInt("tokens"), result.getLong("number")), FIND_LOST_PAYMENTS));
    }

    /**
     * Store a new booster.
     *
     * @param _booster the booster, without number
     * @return the booster with its number
     */
    public Booster insert(Booster _booster)
    {
        return Sql.inTransaction(m_database, "Could not store a booster", connection ->
                _booster.withId(Sql.insert(connection, INSERT, _booster.buyer().toString(), _booster.level().number(),
                        _booster.hours(), _booster.price(), _booster.invoice(), _booster.follows(),
                        _booster.state().name(), Sql.toStored(_booster.boughtAt()))));
    }

    /**
     * Store the state and the dates of a booster.
     *
     * @param _booster the booster
     */
    public void update(Booster _booster)
    {
        Sql.inTransaction(m_database, "Could not update the booster " + _booster.id(), connection ->
                Sql.update(connection, UPDATE, _booster.state().name(), Sql.toStored(_booster.startedAt()),
                        Sql.toStored(_booster.endsAt()), _booster.id()));
    }

    private static Booster read(ResultSet _result) throws SQLException
    {
        return new Booster(_result.getLong("id"), UUID.fromString(_result.getString("buyer")),
                new BoosterLevel(_result.getInt("level")), _result.getInt("hours"), _result.getInt("price"),
                _result.getObject("invoice", Long.class), _result.getObject("follows", Long.class),
                Booster.State.valueOf(_result.getString("state")), Sql.readDate(_result, "bought_at"),
                Sql.readDate(_result, "started_at"), Sql.readDate(_result, "ends_at"));
    }
}
