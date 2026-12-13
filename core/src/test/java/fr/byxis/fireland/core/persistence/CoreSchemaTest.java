package fr.byxis.fireland.core.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CoreSchemaTest
{
    private Database m_database;
    private MigrationRunner m_runner;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = TestDatabase.create();
        m_runner = new MigrationRunner(m_database, Logger.getLogger("test"));
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    @Test
    void createsTheTablesOfANewServer() throws SQLException
    {
        CoreSchema.migrate(m_runner);

        try (Connection connection = m_database.connection(); Statement statement = connection.createStatement())
        {
            assertTrue(statement.execute("SELECT uuid, name, first_joined FROM players"));
            assertTrue(statement.execute("SELECT item_name, recipe_name, item, durability, custom_model_data, command FROM items"));
        }
    }

    @Test
    void keepsThePlayersOfAServerOlderThanTheScripts() throws SQLException
    {
        try (Connection connection = m_database.connection(); Statement statement = connection.createStatement())
        {
            statement.execute("CREATE TABLE players (uuid VARCHAR(36) NOT NULL PRIMARY KEY,"
                    + " name VARCHAR(16) NOT NULL, first_joined DATETIME NOT NULL)");
            statement.execute("INSERT INTO players VALUES ('00000000-0000-0000-0000-000000000001', 'Survivor', NOW())");

            CoreSchema.migrate(m_runner);

            try (ResultSet result = statement.executeQuery("SELECT name FROM players"))
            {
                assertTrue(result.next());
                assertEquals("Survivor", result.getString("name"));
            }
        }
    }
}
