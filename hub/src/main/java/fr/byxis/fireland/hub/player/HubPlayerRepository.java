package fr.byxis.fireland.hub.player;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import fr.byxis.fireland.core.session.PlayerDataRepository;
import fr.byxis.fireland.hub.language.LanguageChoice;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.UUID;

/**
 * The answers and the choices of the players in the database.
 */
public class HubPlayerRepository implements PlayerDataRepository<HubPlayer>
{
    private static final String READ = "SELECT language, rules_version, rules_accepted_at, old_enough, age_answered_at,"
            + " sidebar_hidden FROM hub_players WHERE player = ?";
    private static final String WRITE = "INSERT INTO hub_players"
            + " (player, language, rules_version, rules_accepted_at, old_enough, age_answered_at, sidebar_hidden)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?)"
            + " ON DUPLICATE KEY UPDATE language = VALUES(language), rules_version = VALUES(rules_version),"
            + " rules_accepted_at = VALUES(rules_accepted_at), old_enough = VALUES(old_enough),"
            + " age_answered_at = VALUES(age_answered_at), sidebar_hidden = VALUES(sidebar_hidden)";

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
        RulesAcceptance rules = _data.rules();
        AgeAnswer age = _data.age();
        Sql.inTransaction(m_database, "Could not save the choices of " + _uuid, connection ->
                Sql.update(connection, WRITE, _uuid.toString(),
                        language == null ? null : language.name(),
                        rules == null ? null : rules.version(),
                        rules == null ? null : Sql.toStored(rules.date()),
                        age == null ? null : age.isOldEnough(),
                        age == null ? null : Sql.toStored(age.date()), _data.isSidebarHidden()));
    }

    private static HubPlayer read(ResultSet _result) throws SQLException
    {
        String language = _result.getString("language");
        Instant rulesDate = Sql.readDate(_result, "rules_accepted_at");
        Instant ageDate = Sql.readDate(_result, "age_answered_at");
        return new HubPlayer(
                language == null ? null : LanguageChoice.valueOf(language),
                rulesDate == null ? null : new RulesAcceptance(_result.getInt("rules_version"), rulesDate),
                ageDate == null ? null : new AgeAnswer(_result.getBoolean("old_enough"), ageDate),
                _result.getBoolean("sidebar_hidden"));
    }
}
