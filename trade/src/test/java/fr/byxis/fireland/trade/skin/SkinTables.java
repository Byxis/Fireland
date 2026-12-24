package fr.byxis.fireland.trade.skin;

import fr.byxis.fireland.core.persistence.CoreSchema;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.economy.EconomyDatabase;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.trade.TradeSchema;
import java.sql.SQLException;

/**
 * Give the tests the old table of the shops, with a few skins. This class contains no test.
 */
final class SkinTables
{
    private SkinTables()
    {
    }

    static void create(EconomyDatabase _database) throws SQLException
    {
        MigrationRunner migrations = new MigrationRunner(_database.get(), EconomyServer.logger());
        CoreSchema.migrate(migrations);
        TradeSchema.migrate(migrations);
        _database.execute("CREATE TABLE item_shop (item_name VARCHAR(100), shop VARCHAR(100), price INT, sell INT,"
                + " do_show BOOLEAN NOT NULL DEFAULT TRUE, currency VARCHAR(1), PRIMARY KEY (item_name, shop))"
                + " CHARACTER SET utf8mb3");
        add(_database, "AK Winter", "skin", "J", true);
        add(_database, "M4 Desert", "skin", "J", true);
        add(_database, "SCAR Été", "skin", "J", false);
        add(_database, "Bread", "food", "$", true);
        add(_database, "Wolf", "pets", "J", true);
    }

    static void add(EconomyDatabase _database, String _name, String _shop, String _currency, boolean _isOnSale)
            throws SQLException
    {
        _database.execute("INSERT INTO items (item_name, item, durability, custom_model_data, command) VALUES ('"
                + _name + "', 'FEATHER', 0, 12, 'csp.skin')");
        _database.execute("INSERT INTO item_shop VALUES ('" + _name + "', '" + _shop + "', 200, 0, " + _isOnSale + ", '"
                + _currency + "')");
    }
}
