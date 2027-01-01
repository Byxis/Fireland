package fr.byxis.fireland.world;

import fr.byxis.fireland.core.persistence.MigrationRunner;
import java.util.List;

/**
 * The tables of the world module.
 */
public final class WorldSchema
{
    private static final String MODULE = "world";
    private static final List<String> SCRIPTS = List.of("001_create_players_and_notes.sql",
            "002_add_the_last_safe_zone.sql", "003_name_the_notes.sql", "004_create_stashes.sql", "005_create_envoy.sql");

    private WorldSchema()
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
