package fr.byxis.fireland.economy;

import fr.byxis.fireland.core.persistence.MigrationRunner;
import java.util.List;

/**
 * The tables of the economy module.
 */
public final class EconomySchema
{
    private static final String MODULE = "economy";
    private static final List<String> SCRIPTS = List.of("001_create_tokens_bank_and_boosters.sql",
            "002_create_pocket_money.sql", "003_create_hidden_from_ranking.sql",
            "004_add_the_state_of_the_invoices.sql", "005_create_unlocks.sql");

    private EconomySchema()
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
