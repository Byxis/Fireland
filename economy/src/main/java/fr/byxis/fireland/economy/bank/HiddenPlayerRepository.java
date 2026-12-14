package fr.byxis.fireland.economy.bank;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import java.util.Set;
import java.util.UUID;

/**
 * Read and write the players who are hidden from the ranking of the richest. Every method blocks, so call it off the main
 * thread.
 */
public class HiddenPlayerRepository
{
    private static final String READ = "SELECT player FROM economy_hidden_from_ranking";
    private static final String HIDE = "INSERT IGNORE INTO economy_hidden_from_ranking (player) VALUES (?)";
    private static final String SHOW = "DELETE FROM economy_hidden_from_ranking WHERE player = ?";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     */
    public HiddenPlayerRepository(Database _database)
    {
        this.m_database = _database;
    }

    /**
     * Read the hidden players.
     *
     * @return the players
     */
    public Set<UUID> load()
    {
        return Sql.inTransaction(m_database, "Could not read the players hidden from the ranking", connection ->
                Set.copyOf(Sql.query(connection, result -> UUID.fromString(result.getString("player")), READ)));
    }

    /**
     * Hide a player, or show them again.
     *
     * @param _player   the player
     * @param _isHidden whether to hide them
     * @return false if it was already so
     */
    public boolean replace(UUID _player, boolean _isHidden)
    {
        return Sql.inTransaction(m_database, "Could not change the ranking for " + _player, connection ->
                Sql.update(connection, _isHidden ? HIDE : SHOW, _player.toString()) > 0);
    }
}
