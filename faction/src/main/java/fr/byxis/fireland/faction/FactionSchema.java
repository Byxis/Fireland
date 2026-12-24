package fr.byxis.fireland.faction;

import fr.byxis.fireland.core.persistence.MigrationRunner;
import java.util.List;

/**
 * The tables of the faction module.
 */
public final class FactionSchema
{
    private static final String MODULE = "faction";
    private static final List<String> SCRIPTS = List.of("001_create_factions.sql", "002_create_bunkers.sql",
            "003_create_zones.sql", "004_create_bounties.sql");

    private FactionSchema()
    {
    }

    /**
     * Create the tables, or bring them up to date.
     *
     * @param _runner the runner of the database scripts
     */
    public static void migrate(MigrationRunner _runner)
    {
        _runner.migrate(MODULE, SCRIPTS);
    }
}
