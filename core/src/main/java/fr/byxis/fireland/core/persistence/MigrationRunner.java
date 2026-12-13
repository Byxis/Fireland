package fr.byxis.fireland.core.persistence;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Bring the tables of a module up to date with its numbered SQL scripts.
 *
 * <p>The scripts are resources named {@code db/<module>/<script>}. Each one runs once, and the schema_migrations table
 * remembers it. MariaDB commits every table change at once, so a script that fails halfway runs again from its start:
 * write scripts that can be repeated, for example with {@code IF NOT EXISTS}.</p>
 */
public class MigrationRunner
{
    private static final String CREATE_HISTORY = "CREATE TABLE IF NOT EXISTS schema_migrations ("
            + "module VARCHAR(32) NOT NULL,"
            + "script VARCHAR(128) NOT NULL,"
            + "applied_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,"
            + "PRIMARY KEY (module, script)"
            + ")";
    private static final String SELECT_APPLIED = "SELECT script FROM schema_migrations WHERE module = ?";
    private static final String INSERT_APPLIED = "INSERT INTO schema_migrations (module, script) VALUES (?, ?)";
    private static final String STATEMENT_END = ";\\s*(?:\\R|$)";

    private final Database m_database;
    private final Logger m_logger;

    /**
     * Create the runner.
     *
     * @param _database the database to update
     * @param _logger   the logger that reports the applied scripts
     */
    public MigrationRunner(Database _database, Logger _logger)
    {
        this.m_database = _database;
        this.m_logger = _logger;
    }

    /**
     * Run the scripts of a module that were never applied, in the given order.
     * If a script fails, the next ones do not run.
     *
     * @param _module  the name of the module, which is also the folder of its scripts
     * @param _scripts the file names of all its scripts, oldest first
     */
    public void migrate(String _module, List<String> _scripts)
    {
        try (Connection connection = m_database.connection())
        {
            Set<String> applied = findApplied(connection, _module);
            for (String script : _scripts)
            {
                if (!applied.contains(script))
                {
                    apply(connection, _module, script);
                }
            }
        }
        catch (SQLException e)
        {
            throw new RepositoryException("Could not update the tables of " + _module, e);
        }
    }

    private static Set<String> findApplied(Connection _connection, String _module) throws SQLException
    {
        try (Statement statement = _connection.createStatement())
        {
            statement.execute(CREATE_HISTORY);
        }
        Set<String> applied = new HashSet<>();
        try (PreparedStatement statement = _connection.prepareStatement(SELECT_APPLIED))
        {
            statement.setString(1, _module);
            try (ResultSet result = statement.executeQuery())
            {
                while (result.next())
                {
                    applied.add(result.getString("script"));
                }
            }
        }
        return applied;
    }

    private void apply(Connection _connection, String _module, String _script) throws SQLException
    {
        try (Statement statement = _connection.createStatement())
        {
            for (String sql : readScript(_module, _script).split(STATEMENT_END))
            {
                if (!sql.isBlank())
                {
                    statement.execute(sql);
                }
            }
        }
        try (PreparedStatement statement = _connection.prepareStatement(INSERT_APPLIED))
        {
            statement.setString(1, _module);
            statement.setString(2, _script);
            statement.executeUpdate();
        }
        m_logger.info(() -> "Applied the database script " + _module + "/" + _script);
    }

    private static String readScript(String _module, String _script)
    {
        String path = "db/" + _module + "/" + _script;
        try (InputStream stream = MigrationRunner.class.getClassLoader().getResourceAsStream(path))
        {
            if (stream == null)
            {
                throw new IllegalArgumentException("Missing database script " + path);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException("Could not read the database script " + path, e);
        }
    }
}
