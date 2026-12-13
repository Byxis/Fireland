package fr.byxis.fireland.analytics;

import fr.byxis.fireland.core.persistence.MigrationRunner;
import java.util.List;

/**
 * The tables of the analytics module.
 */
public final class AnalyticsSchema
{
    private static final String MODULE = "analytics";
    private static final List<String> SCRIPTS = List.of("001_create_facts.sql");

    private AnalyticsSchema()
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
