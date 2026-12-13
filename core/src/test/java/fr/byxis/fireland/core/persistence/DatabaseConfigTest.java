package fr.byxis.fireland.core.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class DatabaseConfigTest
{
    private static ConfigurationSection createSection()
    {
        ConfigurationSection section = new YamlConfiguration().createSection("databases.fireland");
        section.set("host", "localhost");
        section.set("name", "fireland");
        section.set("user", "player");
        section.set("pass", "secret");
        return section;
    }

    @Test
    void readsTheSettingsAndUsesTheDefaultPort()
    {
        DatabaseConfig config = DatabaseConfig.from(createSection());

        assertEquals(new DatabaseConfig("localhost", 3306, "fireland", "player", "secret"), config);
        assertEquals("jdbc:mariadb://localhost:3306/fireland", config.jdbcUrl());
    }

    @Test
    void namesTheMissingSetting()
    {
        ConfigurationSection section = createSection();
        section.set("host", "");

        Exception error = assertThrows(IllegalArgumentException.class, () -> DatabaseConfig.from(section));

        assertTrue(error.getMessage().contains("databases.fireland.host"));
    }

    @Test
    void neverShowsThePassword()
    {
        assertFalse(DatabaseConfig.from(createSection()).toString().contains("secret"));
    }
}
