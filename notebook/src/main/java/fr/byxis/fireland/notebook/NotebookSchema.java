package fr.byxis.fireland.notebook;

import fr.byxis.fireland.core.persistence.MigrationRunner;
import java.util.List;

/**
 * The tables of the notebook module.
 */
public final class NotebookSchema
{
    private static final String MODULE = "notebook";
    private static final List<String> SCRIPTS = List.of("001_create_notebook.sql", "002_create_news.sql");

    private NotebookSchema()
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
