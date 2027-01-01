package fr.byxis.fireland.world.envoy;

import fr.byxis.fireland.common.place.BlockPlace;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import java.util.Optional;

/**
 * Keeps the drop in {@code world_envoy}.
 */
public class EnvoyRepository implements EnvoyStore
{
    private static final String READ = "SELECT world, x, y, z, kind, look, ends_at, claimed, content FROM world_envoy";
    private static final String WRITE = "INSERT INTO world_envoy (world, x, y, z, kind, look, ends_at, claimed, content) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String DELETE = "DELETE FROM world_envoy";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the table of the drop
     */
    public EnvoyRepository(Database _database)
    {
        this.m_database = _database;
    }

    @Override
    public Optional<SavedDrop> find()
    {
        return Sql.inTransaction(m_database, "Could not read the supply drop", connection ->
                Sql.query(connection, result -> new SavedDrop(
                        new BlockPlace(result.getString("world"), result.getInt("x"), result.getInt("y"), result.getInt("z")),
                        EnvoyKind.valueOf(result.getString("kind")), EnvoyLook.valueOf(result.getString("look")), Sql.readDate(result, "ends_at"),
                        result.getBoolean("claimed"), result.getBytes("content")), READ))
                .stream().findFirst();
    }

    @Override
    public void replace(Optional<SavedDrop> _drop)
    {
        Sql.inTransaction(m_database, "Could not save the supply drop", connection ->
        {
            Sql.update(connection, DELETE);
            if (_drop.isPresent())
            {
                SavedDrop drop = _drop.get();
                Sql.update(connection, WRITE, drop.place().world(), drop.place().x(), drop.place().y(),
                        drop.place().z(), drop.kind().name(), drop.look().name(), Sql.toStored(drop.endsAt()), drop.isClaimed(),
                        drop.content());
            }
            return _drop.isPresent();
        });
    }
}
