package fr.byxis.fireland.trade.skin;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import fr.byxis.fireland.trade.shop.PermissionArticle;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Read and write the skins on sale and the next rotation. The skins are the articles of the rotating shop of
 * {@code shops.yml}. Every method blocks, so call it off the main thread.
 *
 * <p>Each change gives back what is stored after it, so two members of the staff who work together see the same thing.
 */
public class SkinRepository
{
    private static final String FIND_ON_SALE = "SELECT skin FROM trade_skins_on_sale";
    private static final String ADD_ON_SALE = "INSERT IGNORE INTO trade_skins_on_sale (skin) VALUES (?)";
    private static final String REMOVE_ON_SALE = "DELETE FROM trade_skins_on_sale WHERE skin = ?";
    private static final String CLOSE_SALE = "DELETE FROM trade_skins_on_sale";
    private static final String FIND_NEXT = "SELECT skin FROM trade_next_skins";
    private static final String ADD_NEXT = "INSERT IGNORE INTO trade_next_skins (skin) VALUES (?)";
    private static final String REMOVE_NEXT = "DELETE FROM trade_next_skins WHERE skin = ?";
    private static final String CLEAR_NEXT = "DELETE FROM trade_next_skins";
    private static final String FIND_DATE = "SELECT starts_at FROM trade_skin_rotation";
    private static final String SET_DATE = "REPLACE INTO trade_skin_rotation (id, starts_at) VALUES (1, ?)";
    private static final String CLEAR_DATE = "DELETE FROM trade_skin_rotation";
    private static final String NOT_CHANGED = "Could not change the skins on sale";

    private final Database m_database;
    private final List<PermissionArticle> m_skins;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of this module
     * @param _skins    the articles of the rotating shop, in the order of the menu
     */
    public SkinRepository(Database _database, List<PermissionArticle> _skins)
    {
        this.m_database = _database;
        this.m_skins = List.copyOf(_skins);
    }

    /**
     * Read the skins and the next rotation.
     *
     * @return the rotation
     */
    public SkinRotation find()
    {
        return Sql.inTransaction(m_database, "Could not read the skins", this::read);
    }

    /**
     * Start or stop the sale of a skin, at once.
     *
     * @param _skin     the permission of the skin
     * @param _isOnSale whether the players can buy it
     * @return the rotation after the change
     */
    public SkinRotation setOnSale(String _skin, boolean _isOnSale)
    {
        return change(_isOnSale ? ADD_ON_SALE : REMOVE_ON_SALE, _skin);
    }

    /**
     * Add a skin to the next rotation, or take it out.
     *
     * @param _skin   the permission of the skin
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
                Sql.updateAll(connection, ADD_ON_SALE, next, skin -> new Object[] {skin.permission()});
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

    private SkinRotation read(Connection _connection) throws SQLException
    {
        Set<String> onSale = new HashSet<>(Sql.query(_connection, result -> result.getString("skin"), FIND_ON_SALE));
        Set<String> next = new HashSet<>(Sql.query(_connection, result -> result.getString("skin"), FIND_NEXT));
        List<Skin> skins = m_skins.stream()
                .map(article -> new Skin(article.permission(), article.name(), article.icon(), article.model(),
                        article.price(), onSale.contains(article.permission()), next.contains(article.permission())))
                .toList();
        return new SkinRotation(skins, readDate(_connection));
    }

    private static Instant readDate(Connection _connection) throws SQLException
    {
        return Sql.query(_connection, result -> Sql.readDate(result, "starts_at"), FIND_DATE).stream()
                .findFirst().orElse(null);
    }
}
