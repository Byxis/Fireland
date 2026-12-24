package fr.byxis.fireland.survival;

import fr.byxis.fireland.core.persistence.MigrationRunner;
import java.util.List;

/**
 * The tables of the survival module.
 */
public final class SurvivalSchema
{
    private static final String MODULE = "survival";
    private static final List<String> SCRIPTS = List.of("001_create_thirst.sql", "002_add_infection.sql",
            "003_add_broken_leg.sql", "004_create_backpacks.sql");

    private SurvivalSchema()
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
