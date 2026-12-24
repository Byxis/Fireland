package fr.byxis.fireland.analytics.fact;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Read and write the facts. Dates are stored in UTC, whatever the clock of the server or of the database.
 * Every method blocks, so call it off the main thread, except when the server stops.
 */
public class FactRepository
{
    private static final String INSERT = "INSERT INTO analytics_facts"
            + " (type, subject, amount, player, world, x, y, z, occurred_at, server_version)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String COUNT = "SELECT type, COUNT(*) AS facts FROM analytics_facts"
            + " WHERE (? IS NULL OR occurred_at >= ?) GROUP BY type ORDER BY facts DESC, type";
    private static final String RANK = "SELECT subject, COUNT(*) AS facts, COUNT(DISTINCT player) AS players,"
            + " SUM(amount) AS total, ROUND(AVG(amount), 2) AS average FROM analytics_facts"
            + " WHERE type = ? AND (? IS NULL OR occurred_at >= ?) AND (? IS NULL OR server_version = ?)"
            + " GROUP BY subject ORDER BY facts DESC, subject LIMIT ?";
    private static final String FIND_POSITIONS = "SELECT x, y, z FROM analytics_facts"
            + " WHERE world = ? AND (? IS NULL OR type = ?) AND (? IS NULL OR occurred_at >= ?)";
    private static final String DELETE = "DELETE FROM analytics_facts WHERE occurred_at < ? LIMIT ?";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     */
    public FactRepository(Database _database)
    {
        this.m_database = _database;
    }

    /**
     * Write facts in one transaction: either all of them are stored, or none is.
     *
     * @param _facts the facts to write
     */
    public void insertAll(List<Fact> _facts)
    {
        Sql.inTransaction(m_database, "Could not write the facts", connection ->
        {
            Sql.updateAll(connection, INSERT, _facts, FactRepository::toRow);
            return _facts.size();
        });
    }

    /**
     * Count the facts of each type.
     *
     * @param _since the oldest date to count, or empty for all the facts
     * @return the number of facts of each type, the most frequent first, without the types that have none
     */
    public Map<String, Long> countByType(Optional<Instant> _since)
    {
        LocalDateTime since = toStored(_since);
        Map<String, Long> counts = new LinkedHashMap<>();
        read("Could not count the facts", result -> counts.put(result.getString("type"), result.getLong("facts")),
                COUNT, since, since);
        return counts;
    }

    /**
     * Group the facts of one type by subject.
     *
     * @param _type    the name of the type
     * @param _since   the oldest date to read, or empty for all the facts
     * @param _version the version of the plugin, or empty for all the versions
     * @param _limit   how many subjects to return
     * @return the subjects, the most frequent first
     */
    public List<SubjectRank> rank(String _type, Optional<Instant> _since, Optional<String> _version, int _limit)
    {
        LocalDateTime since = toStored(_since);
        String version = _version.orElse(null);
        return read("Could not rank the facts",
                result -> new SubjectRank(result.getString("subject"), result.getLong("facts"),
                        result.getLong("players"), result.getBigDecimal("total"), result.getBigDecimal("average")),
                RANK, _type, since, since, version, version, _limit);
    }

    /**
     * Find where the facts of a world happened.
     *
     * @param _world the name of the world
     * @param _type  the name of the type, or empty for all the types
     * @param _since the oldest date to read, or empty for all the facts
     * @return the position of each fact
     */
    public List<FactPosition> findPositions(String _world, Optional<String> _type, Optional<Instant> _since)
    {
        LocalDateTime since = toStored(_since);
        String type = _type.orElse(null);
        return read("Could not read the positions of the facts",
                result -> new FactPosition(_world, result.getInt("x"), result.getInt("y"), result.getInt("z")),
                FIND_POSITIONS, _world, type, type, since, since);
    }

    /**
     * Delete some of the facts older than a date.
     *
     * @param _date  the date of the oldest fact to keep
     * @param _limit how many facts to delete at most
     * @return how many facts were deleted
     */
    public int deleteBefore(Instant _date, int _limit)
    {
        return Sql.inTransaction(m_database, "Could not delete the old facts",
                connection -> Sql.update(connection, DELETE, Sql.toStored(_date), _limit));
    }

    private <T> List<T> read(String _failure, Sql.RowReader<T> _reader, String _sql, Object... _parameters)
    {
        return Sql.inTransaction(m_database, _failure, connection -> Sql.query(connection, _reader, _sql, _parameters));
    }

    private static Object[] toRow(Fact _fact)
    {
        FactPosition position = _fact.position();
        return new Object[] {_fact.type(), _fact.subject(), _fact.amount(), _fact.player().toString(), position.world(),
            position.x(), position.y(), position.z(), Sql.toStored(_fact.occurredAt()), _fact.serverVersion()};
    }

    private static LocalDateTime toStored(Optional<Instant> _date)
    {
        return Sql.toStored(_date.orElse(null));
    }
}
