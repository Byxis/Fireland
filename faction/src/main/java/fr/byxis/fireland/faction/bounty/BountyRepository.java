package fr.byxis.fireland.faction.bounty;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Read and write the bounties. Every method blocks, so call it off the main thread once the server is started.
 */
class BountyRepository
{
    private static final String READ = "SELECT target, amount, raised_at FROM faction_bounties";
    private static final String CLEAR = "DELETE FROM faction_bounties";
    private static final String WRITE = "INSERT INTO faction_bounties (target, amount, raised_at) VALUES (?, ?, ?)";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of the faction module
     */
    BountyRepository(Database _database)
    {
        this.m_database = _database;
    }

    /**
     * Read every bounty.
     *
     * @return the bounties
     */
    List<Bounty> load()
    {
        return Sql.inTransaction(m_database, "Could not read the bounties", connection -> Sql.query(connection,
                result -> new Bounty(UUID.fromString(result.getString("target")), result.getLong("amount"),
                        Sql.readDate(result, "raised_at")), READ));
    }

    /**
     * Replace every bounty.
     *
     * @param _bounties what to store
     */
    void save(Collection<Bounty> _bounties)
    {
        Sql.inTransaction(m_database, "Could not save the bounties", connection ->
        {
            Sql.update(connection, CLEAR);
            for (Bounty bounty : _bounties)
            {
                Sql.update(connection, WRITE, bounty.target().toString(), bounty.amount(),
                        Sql.toStored(bounty.raisedAt()));
            }
            return null;
        });
    }
}
