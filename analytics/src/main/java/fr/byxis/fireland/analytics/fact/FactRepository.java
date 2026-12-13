package fr.byxis.fireland.analytics.fact;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.RepositoryException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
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
        try (Connection connection = m_database.connection())
        {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(INSERT))
            {
                for (Fact fact : _facts)
                {
                    bind(statement, fact.type(), fact.subject(), fact.amount(), fact.player().toString(),
                            fact.position().world(), fact.position().x(), fact.position().y(), fact.position().z(),
                            toStored(fact.occurredAt()), fact.serverVersion());
                    statement.addBatch();
                }
                statement.executeBatch();
                connection.commit();
            }
            catch (SQLException e)
            {
                connection.rollback();
                throw e;
            }
        }
        catch (SQLException e)
        {
            throw new RepositoryException("Could not write the facts", e);
        }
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
        read("Could not count the facts", COUNT,
                result -> counts.put(result.getString("type"), result.getLong("facts")), since, since);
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
        List<SubjectRank> ranking = new ArrayList<>();
        read("Could not rank the facts", RANK,
                result -> ranking.add(new SubjectRank(result.getString("subject"), result.getLong("facts"),
                        result.getLong("players"), result.getBigDecimal("total"), result.getBigDecimal("average"))),
                _type, since, since, version, version, _limit);
        return ranking;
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
        List<FactPosition> positions = new ArrayList<>();
        read("Could not read the positions of the facts", FIND_POSITIONS,
                result -> positions.add(new FactPosition(_world, result.getInt("x"), result.getInt("y"), result.getInt("z"))),
                _world, type, type, since, since);
        return positions;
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
        try (Connection connection = m_database.connection();
                PreparedStatement statement = connection.prepareStatement(DELETE))
        {
            bind(statement, toStored(_date), _limit);
            return statement.executeUpdate();
        }
        catch (SQLException e)
        {
            throw new RepositoryException("Could not delete the old facts", e);
        }
    }

    private void read(String _failure, String _sql, RowReader _reader, Object... _parameters)
    {
        try (Connection connection = m_database.connection();
                PreparedStatement statement = connection.prepareStatement(_sql))
        {
            bind(statement, _parameters);
            try (ResultSet result = statement.executeQuery())
            {
                while (result.next())
                {
                    _reader.read(result);
                }
            }
        }
        catch (SQLException e)
        {
            throw new RepositoryException(_failure, e);
        }
    }

    private static void bind(PreparedStatement _statement, Object... _parameters) throws SQLException
    {
        for (int i = 0; i < _parameters.length; i++)
        {
            _statement.setObject(i + 1, _parameters[i]);
        }
    }

    private static LocalDateTime toStored(Optional<Instant> _date)
    {
        return _date.map(FactRepository::toStored).orElse(null);
    }

    private static LocalDateTime toStored(Instant _date)
    {
        return LocalDateTime.ofInstant(_date, ZoneOffset.UTC);
    }

    /**
     * Reads one row of a result.
     */
    private interface RowReader
    {
        void read(ResultSet _result) throws SQLException;
    }
}
