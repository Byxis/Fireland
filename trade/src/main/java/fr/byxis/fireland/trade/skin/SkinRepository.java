package fr.byxis.fireland.trade.skin;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import org.bukkit.Material;

/**
 * Read and write the skins on sale and the next rotation. The skins are the articles of the shop {@code skin} in the old
 * tables of the shops, which are not created here. Every method blocks, so call it off the main thread.
 *
 * <p>Each change gives back what is stored after it, so two members of the staff who work together see the same thing.
 */
public class SkinRepository
{
    private static final String SKINS_OF_THE_SHOP = " WHERE shop = 'skin' AND currency = 'J'";
    private static final String FIND_SKINS = "SELECT items.item_name, items.item, items.durability,"
            + " items.custom_model_data, item_shop.price, item_shop.do_show"
            + " FROM item_shop INNER JOIN items ON item_shop.item_name = items.item_name" + SKINS_OF_THE_SHOP
            + " ORDER BY items.item_name";
    private static final String SET_ON_SALE = "UPDATE item_shop SET do_show = ?" + SKINS_OF_THE_SHOP
            + " AND item_name = ?";
    private static final String CLOSE_SALE = "UPDATE item_shop SET do_show = FALSE" + SKINS_OF_THE_SHOP;
    private static final String FIND_NEXT = "SELECT skin FROM trade_next_skins";
    private static final String ADD_NEXT = "INSERT IGNORE INTO trade_next_skins (skin) VALUES (?)";
    private static final String REMOVE_NEXT = "DELETE FROM trade_next_skins WHERE skin = ?";
    private static final String CLEAR_NEXT = "DELETE FROM trade_next_skins";
    private static final String FIND_DATE = "SELECT starts_at FROM trade_skin_rotation";
    private static final String SET_DATE = "REPLACE INTO trade_skin_rotation (id, starts_at) VALUES (1, ?)";
    private static final String CLEAR_DATE = "DELETE FROM trade_skin_rotation";
    private static final String NOT_CHANGED = "Could not change the skins on sale";

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     */
    public SkinRepository(Database _database)
    {
        this.m_database = _database;
    }

    /**
     * Read the skins and the next rotation.
     *
     * @return the rotation
     */
    public SkinRotation find()
    {
        return Sql.inTransaction(m_database, "Could not read the skins", SkinRepository::read);
    }

    /**
     * Start or stop the sale of a skin, at once.
     *
     * @param _skin     the name of the skin
     * @param _isOnSale whether the players can buy it
     * @return the rotation after the change
     */
    public SkinRotation setOnSale(String _skin, boolean _isOnSale)
    {
        return change(SET_ON_SALE, _isOnSale, _skin);
    }

    /**
     * Add a skin to the next rotation, or take it out.
     *
     * @param _skin   the name of the skin
     * @param _isNext whether the next rotation sells it
     * @return the rotation after the change
     */
    public SkinRotation setNext(String _skin, boolean _isNext)
    {
        return change(_isNext ? ADD_NEXT : REMOVE_NEXT, _skin);
    }

    /**
     * Choose when the next rotation starts.
     *
     * @param _date the date
     * @return the rotation after the change
     */
    public SkinRotation plan(Instant _date)
    {
        return change(SET_DATE, Sql.toStored(_date));
    }

    /**
     * Forget when the next rotation starts, and keep its skins.
     *
     * @return the rotation after the change
     */
    public SkinRotation cancelDate()
    {
        return change(CLEAR_DATE);
    }

    /**
     * Start the next rotation if its date is reached: its skins replace the ones on sale, and an empty rotation can be
     * prepared again. Everything changes together, or nothing. Without any skin left to sell, the shop does not change.
     *
     * @param _now the current time
     * @return how many skins are now on sale, 0 if the shop did not change, or nothing if it is too early
     */
    public OptionalInt startIfDue(Instant _now)
    {
        return Sql.inTransaction(m_database, "Could not start the rotation of the skins", connection ->
        {
            Instant date = readDate(connection);
            if (date == null || date.isAfter(_now))
            {
                return OptionalInt.empty();
            }
            List<Skin> next = read(connection).skins().stream().filter(Skin::isNext).toList();
            if (!next.isEmpty())
            {
                Sql.update(connection, CLOSE_SALE);
                Sql.updateAll(connection, SET_ON_SALE, next, skin -> new Object[] {true, skin.name()});
            }
            Sql.update(connection, CLEAR_NEXT);
            Sql.update(connection, CLEAR_DATE);
            return OptionalInt.of(next.size());
        });
    }

    private SkinRotation change(String _sql, Object... _parameters)
    {
        return Sql.inTransaction(m_database, NOT_CHANGED, connection ->
        {
            Sql.update(connection, _sql, _parameters);
            return read(connection);
        });
    }

    private static SkinRotation read(Connection _connection) throws SQLException
    {
        Set<String> next = new HashSet<>(Sql.query(_connection, result -> result.getString("skin"), FIND_NEXT));
        List<Skin> skins = Sql.query(_connection, result ->
        {
            String name = result.getString("item_name");
            return new Skin(name, Material.getMaterial(result.getString("item")), result.getInt("custom_model_data"),
                    result.getInt("durability"), result.getInt("price"), result.getBoolean("do_show"), next.contains(name));
        }, FIND_SKINS);
        return new SkinRotation(skins, readDate(_connection));
    }

    private static Instant readDate(Connection _connection) throws SQLException
    {
        return Sql.query(_connection, result -> Sql.readDate(result, "starts_at"), FIND_DATE).stream()
                .findFirst().orElse(null);
    }
}
