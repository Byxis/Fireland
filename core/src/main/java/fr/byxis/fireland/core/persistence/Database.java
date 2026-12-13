package fr.byxis.fireland.core.persistence;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;

/**
 * The only connection pool of the plugin.
 * A connection goes back to the pool when it is closed, so always open it in a try-with-resources.
 */
public class Database implements AutoCloseable
{
    private static final String DRIVER = "org.mariadb.jdbc.Driver";
    private static final int MAXIMUM_CONNECTIONS = 30;
    private static final int IDLE_CONNECTIONS = 10;
    private static final Duration CONNECTION_TIMEOUT = Duration.ofMinutes(1);
    private static final Duration LEAK_THRESHOLD = Duration.ofMinutes(1);
    private static final Duration IDLE_TIMEOUT = Duration.ofMinutes(10);
    private static final Duration MAXIMUM_LIFETIME = Duration.ofMinutes(20);

    private final HikariDataSource m_dataSource;

    private Database(HikariDataSource _dataSource)
    {
        this.m_dataSource = _dataSource;
    }

    /**
     * Connect to the database. This fails if the database cannot be reached.
     *
     * @param _config where the database is and how to sign in
     * @return the connected database, to close when the plugin stops
     */
    public static Database connect(DatabaseConfig _config)
    {
        return new Database(new HikariDataSource(createPoolConfig(_config)));
    }

    private static HikariConfig createPoolConfig(DatabaseConfig _config)
    {
        HikariConfig pool = new HikariConfig();
        pool.setPoolName("FirelandPool");
        pool.setDriverClassName(DRIVER);
        pool.setJdbcUrl(_config.jdbcUrl());
        pool.setUsername(_config.user());
        pool.setPassword(_config.password());
        pool.setMaximumPoolSize(MAXIMUM_CONNECTIONS);
        pool.setMinimumIdle(IDLE_CONNECTIONS);
        pool.setConnectionTimeout(CONNECTION_TIMEOUT.toMillis());
        pool.setLeakDetectionThreshold(LEAK_THRESHOLD.toMillis());
        pool.setIdleTimeout(IDLE_TIMEOUT.toMillis());
        pool.setMaxLifetime(MAXIMUM_LIFETIME.toMillis());
        return pool;
    }

    /**
     * Borrow a connection from the pool. This can block, so call it off the main thread.
     *
     * @return the connection, to close after use
     * @throws SQLException if no connection is available in time
     */
    public Connection connection() throws SQLException
    {
        return m_dataSource.getConnection();
    }

    /**
     * Close every connection of the pool.
     */
    @Override
    public void close()
    {
        m_dataSource.close();
    }
}
