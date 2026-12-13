package fr.byxis.fireland.core.persistence;

import org.bukkit.configuration.ConfigurationSection;

/**
 * Where the MariaDB database is and how to sign in.
 *
 * @param host     the host name of the server
 * @param port     the port of the server
 * @param name     the name of the database
 * @param user     the user to sign in with
 * @param password the password of the user
 */
public record DatabaseConfig(String host, int port, String name, String user, String password)
{
    private static final int DEFAULT_PORT = 3306;

    /**
     * Read the settings from a section of config.yml.
     *
     * @param _section the section with the host, port, name, user and pass keys
     * @return the settings
     * @throws IllegalArgumentException if the host, the name or the user is missing
     */
    public static DatabaseConfig from(ConfigurationSection _section)
    {
        return new DatabaseConfig(
                require(_section, "host"),
                _section.getInt("port", DEFAULT_PORT),
                require(_section, "name"),
                require(_section, "user"),
                _section.getString("pass", ""));
    }

    private static String require(ConfigurationSection _section, String _key)
    {
        String value = _section.getString(_key, "");
        if (value.isBlank())
        {
            throw new IllegalArgumentException("Missing '" + _section.getCurrentPath() + "." + _key + "' in config.yml");
        }
        return value;
    }

    /**
     * Get the address of the database for JDBC.
     *
     * @return the JDBC URL
     */
    public String jdbcUrl()
    {
        return "jdbc:mariadb://" + host + ":" + port + "/" + name;
    }

    /**
     * Describe the settings without the password, so that they can be logged.
     *
     * @return the user and the address
     */
    @Override
    public String toString()
    {
        return user + "@" + jdbcUrl();
    }
}
