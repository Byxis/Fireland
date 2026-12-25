package fr.byxis.fireland.hub;

import fr.byxis.fireland.core.persistence.MigrationRunner;
import java.util.List;

/**
 * The tables of the hub module.
 */
public final class HubSchema
{
    private static final String MODULE = "hub";
    private static final List<String> SCRIPTS = List.of("001_create_players.sql", "002_add_answers.sql", "003_add_sidebar.sql",
            "004_create_away_items.sql");

    private HubSchema()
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
