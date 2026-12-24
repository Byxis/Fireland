package fr.byxis.fireland.trade;

import fr.byxis.fireland.core.persistence.MigrationRunner;
import java.util.List;

/**
 * The tables of the trade module.
 */
public final class TradeSchema
{
    private static final String MODULE = "trade";
    private static final List<String> SCRIPTS = List.of("001_create_the_rotation_of_the_skins.sql");

    private TradeSchema()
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
