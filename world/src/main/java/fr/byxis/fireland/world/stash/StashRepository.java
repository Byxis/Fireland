package fr.byxis.fireland.world.stash;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The stashes in the database. Every method blocks.
 */
public class StashRepository
{
    private static final String READ = "SELECT world, x, y, z, buried_at FROM world_stashes";
    private static final String WRITE = "INSERT INTO world_stashes (world, x, y, z, buried_at) VALUES (?, ?, ?, ?, ?)";
    private static final String DELETE = "DELETE FROM world_stashes";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     */
    public StashRepository(Database _database)
    {
        this.m_database = _database;
    }

    /**
     * Read every stash.
     *
     * @return when each one appeared
     */
    public Map<StashPlace, Instant> findAll()
    {
        return Sql.inTransaction(m_database, "Could not read the stashes", connection ->
                Sql.query(connection, result -> Map.entry(
                        new StashPlace(result.getString("world"), result.getInt("x"), result.getInt("y"), result.getInt("z")),
                        Sql.readDate(result, "buried_at")), READ))
                .stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    /**
     * Store every stash, in place of the old ones.
     *
     * @param _stashes when each one appeared
     */
    public void replaceAll(Map<StashPlace, Instant> _stashes)
    {
        Sql.inTransaction(m_database, "Could not save the stashes", connection ->
        {
            Sql.update(connection, DELETE);
            Sql.updateAll(connection, WRITE, _stashes.entrySet(), stash -> parametersOf(stash.getKey(), stash.getValue()));
            return _stashes.size();
        });
    }

    private static Object[] parametersOf(StashPlace _place, Instant _buried)
    {
        return new Object[] {_place.world(), _place.x(), _place.y(), _place.z(), Sql.toStored(_buried)};
    }
}
