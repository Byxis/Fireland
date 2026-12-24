package fr.byxis.fireland.nest;

import fr.byxis.fireland.core.persistence.MigrationRunner;
import java.util.List;

/**
 * The table of the nest module.
 */
public final class NestSchema
{
    private static final String MODULE = "nest";
    private static final List<String> SCRIPTS = List.of("001_create_completions.sql", "002_add_pet.sql");

    private NestSchema()
    {
    }

    /**
     * Create the table, or bring it up to date.
     *
     * @param _runner the runner of the database scripts
     */
    public static void migrate(MigrationRunner _runner)
    {
        _runner.migrate(MODULE, SCRIPTS);
    }
}
