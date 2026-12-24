package fr.byxis.fireland.core.persistence;

import java.util.List;

/**
 * The tables of the core module.
 */
public final class CoreSchema
{
    private static final String MODULE = "core";
    private static final List<String> SCRIPTS = List.of("001_create_players_and_items.sql",
            "002_add_the_date_of_the_names.sql");

    private CoreSchema()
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
