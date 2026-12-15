package fr.byxis.fireland.progression;

import fr.byxis.fireland.core.persistence.MigrationRunner;
import java.util.List;

/**
 * The tables of the progression module.
 */
public final class ProgressionSchema
{
    private static final String MODULE = "progression";
    private static final List<String> SCRIPTS = List.of("001_create_progression.sql");

    private ProgressionSchema()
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
