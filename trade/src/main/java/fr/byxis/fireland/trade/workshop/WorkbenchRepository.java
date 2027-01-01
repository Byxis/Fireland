package fr.byxis.fireland.trade.workshop;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import fr.byxis.fireland.core.session.PlayerDataRepository;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Load and save the workbenches. A save replaces everything the player had in one transaction.
 */
public class WorkbenchRepository implements PlayerDataRepository<Workbench>
{
    private static final String SELECT_CRAFTS = "SELECT id, recipe, materials, started_at, ready_at, is_protected"
            + " FROM trade_crafts WHERE player = ?";
    private static final String SELECT_RECIPES = "SELECT recipe, made, is_known FROM trade_recipes WHERE player = ?";
    private static final String SELECT_MANUALS = "SELECT manual FROM trade_manuals WHERE player = ?";
    private static final String DELETE_MANUALS = "DELETE FROM trade_manuals WHERE player = ?";
    private static final String INSERT_MANUAL = "INSERT INTO trade_manuals (player, manual) VALUES (?, ?)";
    private static final String DELETE_CRAFTS = "DELETE FROM trade_crafts WHERE player = ?";
    private static final String DELETE_RECIPES = "DELETE FROM trade_recipes WHERE player = ?";
    private static final String INSERT_CRAFT = "INSERT INTO trade_crafts"
            + " (player, id, recipe, materials, started_at, ready_at, is_protected) VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String INSERT_RECIPE = "INSERT INTO trade_recipes (player, recipe, made, is_known)"
            + " VALUES (?, ?, ?, ?)";

    private static final String MATERIAL_SEPARATOR = ",";
    private static final String AMOUNT_SEPARATOR = "=";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     */
    public WorkbenchRepository(Database _database)
    {
        this.m_database = _database;
    }

    @Override
    public Workbench load(UUID _uuid)
    {
        String player = _uuid.toString();
        return Sql.inTransaction(m_database, "Could not load the workbench of " + player, connection -> new Workbench(
                Sql.query(connection, WorkbenchRepository::readCraft, SELECT_CRAFTS, player),
                loadRecipes(connection, player),
                Set.copyOf(Sql.query(connection, result -> Manual.valueOf(result.getString("manual")), SELECT_MANUALS,
                        player))));
    }

    @Override
    public void save(UUID _uuid, Workbench _data)
    {
        String player = _uuid.toString();
        Sql.inTransaction(m_database, "Could not save the workbench of " + player, connection ->
        {
            replace(connection, player, _data);
            return _data;
        });
    }

    private static Craft readCraft(ResultSet _result) throws SQLException
    {
        return new Craft(UUID.fromString(_result.getString("id")), _result.getString("recipe"),
                readMaterials(_result.getString("materials")), Sql.readDate(_result, "started_at"), Sql.readDate(_result, "ready_at"), _result.getBoolean("is_protected"));
    }

    private static Map<String, Integer> readMaterials(String _stored)
    {
        return Arrays.stream(_stored.split(MATERIAL_SEPARATOR))
                .filter(material -> !material.isEmpty())
                .map(material -> material.split(AMOUNT_SEPARATOR, 2))
                .collect(Collectors.toMap(material -> material[0], material -> Integer.parseInt(material[1])));
    }

    private static String writeMaterials(Map<String, Integer> _materials)
    {
        return new TreeMap<>(_materials).entrySet().stream()
                .map(material -> material.getKey() + AMOUNT_SEPARATOR + material.getValue())
                .collect(Collectors.joining(MATERIAL_SEPARATOR));
    }

    private static Map<String, RecipeProgress> loadRecipes(Connection _connection, String _player) throws SQLException
    {
        return Sql.query(_connection, result -> Map.entry(result.getString("recipe"),
                new RecipeProgress(result.getInt("made"), result.getBoolean("is_known"))), SELECT_RECIPES, _player)
                .stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    private static void replace(Connection _connection, String _player, Workbench _data) throws SQLException
    {
        Sql.update(_connection, DELETE_CRAFTS, _player);
        Sql.update(_connection, DELETE_RECIPES, _player);
        Sql.update(_connection, DELETE_MANUALS, _player);
        for (Manual manual : _data.manuals())
        {
            Sql.update(_connection, INSERT_MANUAL, _player, manual.name());
        }
        for (Craft craft : _data.crafts())
        {
            Sql.update(_connection, INSERT_CRAFT, _player, craft.id().toString(), craft.recipe(), writeMaterials(craft.materials()),
                    Sql.toStored(craft.startedAt()), Sql.toStored(craft.readyAt()), craft.isProtected());
        }
        for (Map.Entry<String, RecipeProgress> recipe : _data.recipes().entrySet())
        {
            Sql.update(_connection, INSERT_RECIPE, _player, recipe.getKey(), recipe.getValue().made(),
                    recipe.getValue().isKnown());
        }
    }
}
