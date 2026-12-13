package fr.byxis.fireland.core.persistence;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicInteger;
import org.testcontainers.mariadb.MariaDBContainer;

/**
 * Give the tests of every module an empty MariaDB database. This is a tool for the tests and contains no test.
 * The server starts in Docker for the first test that needs it, and stops with the test run.
 */
public final class TestDatabase
{
    private static final String IMAGE = "mariadb:13.1";
    private static final String ROOT = "root";
    private static final AtomicInteger CREATED = new AtomicInteger();

    private TestDatabase()
    {
    }

    /**
     * Create a new database, not shared with any other test.
     *
     * @return the database, to close after the test
     * @throws SQLException if the database cannot be created
     */
    public static Database create() throws SQLException
    {
        MariaDBContainer server = Server.INSTANCE;
        String name = "test_" + CREATED.incrementAndGet();
        try (Connection connection = DriverManager.getConnection(server.getJdbcUrl(), ROOT, server.getPassword());
                Statement statement = connection.createStatement())
        {
            statement.execute("CREATE DATABASE " + name);
        }
        return Database.connect(new DatabaseConfig(
                server.getHost(), server.getFirstMappedPort(), name, ROOT, server.getPassword()));
    }

    private static final class Server
    {
        private static final MariaDBContainer INSTANCE = start();

        private static MariaDBContainer start()
        {
            MariaDBContainer server = new MariaDBContainer(IMAGE);
            server.start();
            return server;
        }
    }
}
