package fr.byxis.fireland.core.persistence;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.util.UUID;

/**
 * An empty database in memory that understands the MariaDB syntax.
 */
public final class TestDatabase
{
    private TestDatabase()
    {
    }

    /**
     * Create a new database, not shared with any other test.
     *
     * @return the database, to close after the test
     */
    public static Database create()
    {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MariaDB;DATABASE_TO_LOWER=TRUE");
        config.setMaximumPoolSize(2);
        return new Database(new HikariDataSource(config));
    }
}
