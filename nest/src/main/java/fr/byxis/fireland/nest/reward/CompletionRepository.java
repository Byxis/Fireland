package fr.byxis.fireland.nest.reward;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import fr.byxis.fireland.core.session.PlayerDataRepository;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Read and write the successes of the players.
 */
public class CompletionRepository implements PlayerDataRepository<Completions>
{
    private static final String READ = "SELECT nest, last_success, last_reward, successes, pet FROM nest_completions"
            + " WHERE player = ?";
    private static final String WRITE = "INSERT INTO nest_completions (player, nest, last_success, last_reward, successes, pet)"
            + " VALUES (?, ?, ?, ?, ?, ?)";
    private static final String CLEAR = "DELETE FROM nest_completions WHERE player = ?";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the table of {@link fr.byxis.fireland.nest.NestSchema}
     */
    public CompletionRepository(Database _database)
    {
        this.m_database = _database;
    }

    @Override
    public Completions load(UUID _uuid)
    {
        return Sql.inTransaction(m_database, "Could not read the nests of " + _uuid, connection ->
                new Completions(Sql.query(connection, result -> Map.entry(result.getString("nest"),
                        new Completion(Sql.readDate(result, "last_success"), Sql.readDate(result, "last_reward"),
                                result.getInt("successes"), result.getString("pet"))), READ, _uuid.toString()).stream()
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue))));
    }

    @Override
    public void save(UUID _uuid, Completions _data)
    {
        String player = _uuid.toString();
        Sql.inTransaction(m_database, "Could not save the nests of " + _uuid, connection ->
        {
            Sql.update(connection, CLEAR, player);
            for (Map.Entry<String, Completion> nest : _data.nests().entrySet())
            {
                Completion completion = nest.getValue();
                Sql.update(connection, WRITE, player, nest.getKey(), Sql.toStored(completion.lastSuccess()),
                        Sql.toStored(completion.lastReward()), completion.successes(), completion.pet());
            }
            return null;
        });
    }
}
