package fr.byxis.fireland.trade.skin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.byxis.fireland.core.persistence.RepositoryException;
import fr.byxis.fireland.core.persistence.Sql;
import fr.byxis.fireland.economy.EconomyDatabase;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.OptionalInt;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SkinRepositoryTest
{
    private static final Instant DATE = Instant.parse("2027-01-04T17:00:00Z");

    private EconomyDatabase m_database;
    private SkinRepository m_skins;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_database = new EconomyDatabase();
        SkinTables.create(m_database);
        m_skins = new SkinRepository(m_database.get());
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    private static List<String> onSale(SkinRotation _rotation)
    {
        return _rotation.skins().stream().filter(Skin::isOnSale).map(Skin::name).toList();
    }

    @Test
    void readsOnlyTheSkins()
    {
        SkinRotation rotation = m_skins.find();
        assertEquals(List.of("AK Winter", "M4 Desert", "SCAR Été"), rotation.skins().stream().map(Skin::name).toList());
        assertEquals(new Skin("AK Winter", Material.FEATHER, 12, 0, 200, true, false), rotation.skins().getFirst());
        assertNull(rotation.startsAt());
    }

    @Test
    void changesTheSaleOfOneSkin()
    {
        assertEquals(List.of("M4 Desert"), onSale(m_skins.setOnSale("AK Winter", false)));
        assertEquals(List.of("AK Winter", "M4 Desert"), onSale(m_skins.setOnSale("AK Winter", true)));
    }

    @Test
    void waitsForTheDateOfTheRotation()
    {
        m_skins.setNext("SCAR Été", true);
        assertEquals(OptionalInt.empty(), m_skins.startIfDue(DATE));

        assertEquals(DATE, m_skins.plan(DATE).startsAt());
        assertEquals(OptionalInt.empty(), m_skins.startIfDue(DATE.minusSeconds(1)));
        assertEquals(List.of("AK Winter", "M4 Desert"), onSale(m_skins.find()));
    }

    @Test
    void replacesTheSkinsOnSaleOnce() throws SQLException
    {
        m_skins.setNext("SCAR Été", true);
        m_skins.setNext("SCAR Été", true);
        m_skins.setNext("M4 Desert", true);
        m_skins.setNext("AK Winter", true);
        m_skins.setNext("AK Winter", false);
        m_skins.plan(DATE.plusSeconds(60));
        m_skins.plan(DATE);

        assertEquals(OptionalInt.of(2), m_skins.startIfDue(DATE));

        SkinRotation rotation = m_skins.find();
        assertEquals(List.of("M4 Desert", "SCAR Été"), onSale(rotation));
        assertEquals(0, rotation.countNext());
        assertNull(rotation.startsAt());
        assertEquals(OptionalInt.empty(), m_skins.startIfDue(DATE));
        assertEquals(2L, othersOnSale());
    }

    @Test
    void keepsTheSelectionWithoutItsDate()
    {
        m_skins.setNext("SCAR Été", true);
        m_skins.plan(DATE);
        SkinRotation rotation = m_skins.cancelDate();
        assertNull(rotation.startsAt());
        assertEquals(1, rotation.countNext());
    }

    @Test
    void keepsTheShopWhenTheNextSkinsDoNotExistAnyMore() throws SQLException
    {
        m_skins.setNext("SCAR Été", true);
        m_skins.plan(DATE);
        m_database.execute("DELETE FROM item_shop WHERE item_name = 'SCAR Été'");

        assertEquals(OptionalInt.of(0), m_skins.startIfDue(DATE));
        assertEquals(List.of("AK Winter", "M4 Desert"), onSale(m_skins.find()));
        assertEquals(OptionalInt.empty(), m_skins.startIfDue(DATE));
    }

    @Test
    void undoesARotationThatFailsHalfway() throws SQLException
    {
        m_skins.setNext("SCAR Été", true);
        m_skins.plan(DATE);
        m_database.execute("CREATE TRIGGER refuse BEFORE DELETE ON trade_next_skins FOR EACH ROW"
                + " SIGNAL SQLSTATE '45000'");

        assertThrows(RepositoryException.class, () -> m_skins.startIfDue(DATE));
        assertEquals(List.of("AK Winter", "M4 Desert"), onSale(m_skins.find()));

        m_database.execute("DROP TRIGGER refuse");
        assertEquals(OptionalInt.of(1), m_skins.startIfDue(DATE));
        assertEquals(List.of("SCAR Été"), onSale(m_skins.find()));
    }

    private long othersOnSale()
    {
        return Sql.inTransaction(m_database.get(), "", connection -> Sql.query(connection, result -> result.getLong(1),
                "SELECT COUNT(*) FROM item_shop WHERE shop <> 'skin' AND do_show")).getFirst();
    }
}
