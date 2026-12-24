package fr.byxis.fireland.core.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import org.jetbrains.annotations.Nullable;

/**
 * What the repositories of every module share: transactions, parameters and dates. Dates are stored in UTC.
 */
public final class Sql
{
    private Sql()
    {
    }

    /**
     * Do several things together: either all the changes are stored, or none is. This blocks, so call it off the main
     * thread.
     *
     * @param _database the database
     * @param _failure  what to say if it fails
     * @param _work     what to do
     * @param <T>       the type of the result
     * @return the result of the work
     */
    public static <T> T inTransaction(Database _database, String _failure, Work<T> _work)
    {
        try (Connection connection = _database.connection())
        {
            connection.setAutoCommit(false);
            try
            {
                T result = _work.run(connection);
                connection.commit();
                return result;
            }
            catch (SQLException | RuntimeException e)
            {
                connection.rollback();
                throw e;
            }
        }
        catch (SQLException e)
        {
            throw new RepositoryException(_failure, e);
        }
    }

    /**
     * Read rows.
     *
     * @param _connection the connection
     * @param _reader     turns a row into an object
     * @param _sql        the query
     * @param _parameters its parameters, in order
     * @param <T>         the type of an object
     * @return the objects, in the order of the query
     * @throws SQLException if the query fails
     */
    public static <T> List<T> query(Connection _connection, RowReader<T> _reader, String _sql, Object... _parameters)
            throws SQLException
    {
        try (PreparedStatement statement = _connection.prepareStatement(_sql))
        {
            bind(statement, _parameters);
            try (ResultSet result = statement.executeQuery())
            {
                List<T> rows = new ArrayList<>();
                while (result.next())
                {
                    rows.add(_reader.read(result));
                }
                return rows;
            }
        }
    }

    /**
     * Change rows.
     *
     * @param _connection the connection
     * @param _sql        the change
     * @param _parameters its parameters, in order
     * @return the number of changed rows
     * @throws SQLException if the change fails
     */
    public static int update(Connection _connection, String _sql, Object... _parameters) throws SQLException
    {
        try (PreparedStatement statement = _connection.prepareStatement(_sql))
        {
            bind(statement, _parameters);
            return statement.executeUpdate();
        }
    }

    /**
     * Do the same change for many values, sent together to the database.
     *
     * @param _connection the connection
     * @param _sql        the change
     * @param _values     the values, one for each change
     * @param _parameters gives the parameters of the change for a value, in order
     * @param <T>         the type of a value
     * @throws SQLException if one of the changes fails
     */
    public static <T> void updateAll(Connection _connection, String _sql, Collection<T> _values,
            Function<T, Object[]> _parameters) throws SQLException
    {
        try (PreparedStatement statement = _connection.prepareStatement(_sql))
        {
            for (T value : _values)
            {
                bind(statement, _parameters.apply(value));
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    /**
     * Add a row to a table that numbers its rows.
     *
     * @param _connection the connection
     * @param _sql        the insertion
     * @param _parameters its parameters, in order
     * @return the number of the new row
     * @throws SQLException if the insertion fails
     */
    public static long insert(Connection _connection, String _sql, Object... _parameters) throws SQLException
    {
        try (PreparedStatement statement = _connection.prepareStatement(_sql, Statement.RETURN_GENERATED_KEYS))
        {
            bind(statement, _parameters);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys())
            {
                keys.next();
                return keys.getLong(1);
            }
        }
    }

    private static void bind(PreparedStatement _statement, Object... _parameters) throws SQLException
    {
        for (int i = 0; i < _parameters.length; i++)
        {
            _statement.setObject(i + 1, _parameters[i]);
        }
    }

    /**
     * Convert a date to its stored form.
     *
     * @param _date the date, or null
     * @return the date in UTC, or null
     */
    public static @Nullable LocalDateTime toStored(@Nullable Instant _date)
    {
        return _date == null ? null : LocalDateTime.ofInstant(_date, ZoneOffset.UTC);
    }

    /**
     * Read a stored date.
     *
     * @param _result the row
     * @param _column the name of the column
     * @return the date, or null
     * @throws SQLException if the column cannot be read
     */
    public static @Nullable Instant readDate(ResultSet _result, String _column) throws SQLException
    {
        LocalDateTime date = _result.getObject(_column, LocalDateTime.class);
        return date == null ? null : date.toInstant(ZoneOffset.UTC);
    }

    /**
     * What is done in one transaction.
     *
     * @param <T> the type of the result
     */
    @FunctionalInterface
    public interface Work<T>
    {
        /**
         * Do the work.
         *
         * @param _connection the connection of the transaction
         * @return the result
         * @throws SQLException if a change fails, which cancels them all
         */
        T run(Connection _connection) throws SQLException;
    }

    /**
     * Turns a row into an object.
     *
     * @param <T> the type of the object
     */
    @FunctionalInterface
    public interface RowReader<T>
    {
        /**
         * Read the current row.
         *
         * @param _result the result, placed on the row
         * @return the object
         * @throws SQLException if a column cannot be read
         */
        T read(ResultSet _result) throws SQLException;
    }
}
