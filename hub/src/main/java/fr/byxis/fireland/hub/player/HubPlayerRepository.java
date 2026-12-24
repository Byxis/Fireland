package fr.byxis.fireland.hub.player;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import fr.byxis.fireland.core.session.PlayerDataRepository;
import fr.byxis.fireland.hub.language.LanguageChoice;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

/**
 * The answers and the choices of the players in the database.
 */
public class HubPlayerRepository implements PlayerDataRepository<HubPlayer>
{
    private static final String READ = "SELECT language FROM hub_players WHERE player = ?";
    private static final String WRITE = "INSERT INTO hub_players (player, language) VALUES (?, ?)"
            + " ON DUPLICATE KEY UPDATE language = VALUES(language)";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     */
    public HubPlayerRepository(Database _database)
    {
        this.m_database = _database;
    }

    @Override
    public HubPlayer load(UUID _uuid)
    {
        return Sql.inTransaction(m_database, "Could not read the choices of " + _uuid, connection ->
                Sql.query(connection, HubPlayerRepository::read, READ, _uuid.toString())
                        .stream().findFirst().orElse(HubPlayer.NEW));
    }

    @Override
    public void save(UUID _uuid, HubPlayer _data)
    {
        LanguageChoice language = _data.languageChoice();
        Sql.inTransaction(m_database, "Could not save the choices of " + _uuid, connection ->
                Sql.update(connection, WRITE, _uuid.toString(), language == null ? null : language.name()));
    }

    private static HubPlayer read(ResultSet _result) throws SQLException
    {
        String language = _result.getString("language");
        return new HubPlayer(language == null ? null : LanguageChoice.valueOf(language));
    }
}
