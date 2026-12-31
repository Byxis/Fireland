package fr.byxis.fireland.trade.skin;

import fr.byxis.fireland.core.persistence.CoreSchema;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.economy.EconomyDatabase;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.trade.TradeSchema;
import fr.byxis.fireland.trade.shop.Currency;
import fr.byxis.fireland.trade.shop.PermissionArticle;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;

/**
 * Give the tests the tables of the module and a few skins, two of them on sale. This class contains no test.
 */
final class SkinTables
{
    static final String WINTER = "skin.winter";
    static final String DESERT = "skin.desert";
    static final String SUMMER = "skin.summer";
    static final List<PermissionArticle> SKINS = List.of(skin(WINTER, "AK Winter"), skin(DESERT, "M4 Desert"),
            skin(SUMMER, "<gold>SCAR Été"));

    private SkinTables()
    {
    }

    static void create(EconomyDatabase _database) throws SQLException
    {
        MigrationRunner migrations = new MigrationRunner(_database.get(), EconomyServer.logger());
        CoreSchema.migrate(migrations);
        TradeSchema.migrate(migrations);
        putOnSale(_database, WINTER);
        putOnSale(_database, DESERT);
    }

    static void putOnSale(EconomyDatabase _database, String _skin) throws SQLException
    {
        _database.execute("INSERT INTO trade_skins_on_sale (skin) VALUES ('" + _skin + "')");
    }

    static List<PermissionArticle> withMore(int _count)
    {
        List<PermissionArticle> skins = new ArrayList<>(SKINS);
        for (int i = 0; i < _count; i++)
        {
            skins.add(skin("skin.z" + i, "Z" + i));
        }
        return skins;
    }

    private static PermissionArticle skin(String _permission, String _name)
    {
        return new PermissionArticle(_permission, Material.FEATHER, 12, _name, Currency.TOKENS, 200, false);
    }
}
