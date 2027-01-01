package fr.byxis.fireland.trade;

import fr.byxis.fireland.core.persistence.MigrationRunner;
import java.util.List;

/**
 * The tables of the trade module.
 */
public final class TradeSchema
{
    private static final String MODULE = "trade";
    private static final List<String> SCRIPTS = List.of("001_create_the_rotation_of_the_skins.sql",
            "002_create_crafts_and_recipes.sql", "003_create_the_skins_on_sale.sql",
            "004_create_the_read_manuals.sql");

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
