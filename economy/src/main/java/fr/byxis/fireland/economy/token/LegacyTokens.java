package fr.byxis.fireland.economy.token;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.persistence.Sql;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Copy the balances and the invoices written before the version 6. The old file and the old table are left as they are.
 */
public class LegacyTokens
{
    private static final String IS_EMPTY = "SELECT NOT EXISTS (SELECT 1 FROM economy_tokens)"
            + " AND NOT EXISTS (SELECT 1 FROM economy_invoices)";
    private static final String HAS_HISTORY = "SELECT COUNT(*) FROM information_schema.tables"
            + " WHERE table_schema = DATABASE() AND table_name = 'jeton_history'";
    private static final String INSERT_BALANCE = "INSERT INTO economy_tokens (player, balance) VALUES (?, ?)";
    private static final String COPY_HISTORY = "INSERT INTO economy_invoices"
            + " (number, player, amount, reason, detail, created_at)"
            + " SELECT number, player_uuid, -amount, ?, description, CONVERT_TZ(date, @@session.time_zone, '+00:00')"
            + " FROM jeton_history WHERE number > 0 AND CHAR_LENGTH(player_uuid) = 36";

    private final Database m_database;
    private final Set<UUID> m_reset;
    private final Logger m_logger;

    /**
     * Create the copy.
     *
     * @param _database the database, with the tables of this module
     * @param _reset    the players who start again with zero tokens, because theirs came from tests
     * @param _logger   where the result is written
     */
    public LegacyTokens(Database _database, Set<UUID> _reset, Logger _logger)
    {
        this.m_database = _database;
        this.m_reset = Set.copyOf(_reset);
        this.m_logger = _logger;
    }

    /**
     * Copy everything, or nothing if one part fails. This does nothing once the new tables contain something.
     * It blocks, so call it when the server starts.
     *
     * @param _file the old file of the balances
     * @return whether something was copied
     */
    public boolean copy(Path _file)
    {
        if (!Files.exists(_file))
        {
            return false;
        }
        Map<UUID, Integer> balances = readBalances(_file);
        return Sql.inTransaction(m_database, "Could not copy the old tokens", connection ->
        {
            if (!isTrue(connection, IS_EMPTY))
            {
                return false;
            }
            for (Map.Entry<UUID, Integer> balance : balances.entrySet())
            {
                Sql.update(connection, INSERT_BALANCE, balance.getKey().toString(), balance.getValue());
            }
            int invoices = isTrue(connection, HAS_HISTORY)
                    ? Sql.update(connection, COPY_HISTORY, Reason.LEGACY.name())
                    : 0;
            m_logger.log(Level.INFO, "Copied the tokens of {0} players and {1} invoices",
                    new Object[] {balances.size(), invoices});
            return true;
        });
    }

    private static boolean isTrue(Connection _connection, String _sql) throws SQLException
    {
        return Sql.query(_connection, result -> result.getBoolean(1), _sql).getFirst();
    }

    private Map<UUID, Integer> readBalances(Path _file)
    {
        YamlConfiguration file = new YamlConfiguration();
        try
        {
            file.load(_file.toFile());
        }
        catch (IOException | InvalidConfigurationException e)
        {
            throw new IllegalStateException("Could not read the old tokens in " + _file, e);
        }
        Map<UUID, Integer> balances = new HashMap<>();
        for (String key : file.getKeys(false))
        {
            try
            {
                UUID player = UUID.fromString(key);
                balances.put(player, m_reset.contains(player) ? 0 : file.getInt(key));
            }
            catch (IllegalArgumentException e)
            {
                m_logger.log(Level.WARNING, "Ignored the old tokens of \"{0}\", which is not a player", key);
            }
        }
        return balances;
    }
}
