package fr.byxis.fireland.notebook.player;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import fr.byxis.fireland.core.session.PlayerDataRepository;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Read and write the notebooks of the players, each in one transaction.
 */
public class ProgressRepository implements PlayerDataRepository<Progress>
{
    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of {@link fr.byxis.fireland.notebook.NotebookSchema}
     */
    public ProgressRepository(Database _database)
    {
        this.m_database = _database;
    }

    @Override
    public Progress load(UUID _uuid)
    {
        String player = _uuid.toString();
        return Sql.inTransaction(m_database, "Could not read the notebook of " + _uuid, connection ->
        {
            Map<String, Integer> kills = Sql.query(connection,
                    result -> Map.entry(result.getString("creature"), result.getInt("number")),
                    "SELECT creature, number FROM notebook_kills WHERE player = ?", player).stream()
                    .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
            Set<Fact> discoveries = new HashSet<>(Sql.query(connection,
                    result -> new Fact(Fact.Kind.valueOf(result.getString("kind")), result.getString("name")),
                    "SELECT kind, name FROM notebook_discoveries WHERE player = ?", player));
            Set<String> news = new HashSet<>(Sql.query(connection, result -> result.getString("page"),
                    "SELECT page FROM notebook_news WHERE player = ?", player));
            return new Progress(kills, discoveries, news);
        });
    }

    @Override
    public void save(UUID _uuid, Progress _data)
    {
        String player = _uuid.toString();
        Sql.inTransaction(m_database, "Could not save the notebook of " + _uuid, connection ->
        {
            Sql.update(connection, "DELETE FROM notebook_kills WHERE player = ?", player);
            Sql.update(connection, "DELETE FROM notebook_discoveries WHERE player = ?", player);
            Sql.update(connection, "DELETE FROM notebook_news WHERE player = ?", player);
            insert(connection, "notebook_kills (player, creature, number)", _data.kills().entrySet().stream()
                    .map(kill -> List.<Object>of(player, kill.getKey(), kill.getValue())).toList());
            insert(connection, "notebook_discoveries (player, kind, name)", _data.discoveries().stream()
                    .map(fact -> List.<Object>of(player, fact.kind().name(), fact.name())).toList());
            insert(connection, "notebook_news (player, page)", _data.news().stream()
                    .map(page -> List.<Object>of(player, page)).toList());
            return null;
        });
    }

    private static void insert(Connection _connection, String _table, List<List<Object>> _rows) throws SQLException
    {
        if (!_rows.isEmpty())
        {
            Sql.update(_connection, "INSERT INTO " + _table + " VALUES "
                    + String.join(", ", Collections.nCopies(_rows.size(),
                            "(" + String.join(", ", Collections.nCopies(_rows.getFirst().size(), "?")) + ")")),
                    _rows.stream().flatMap(List::stream).toArray());
        }
    }
}
