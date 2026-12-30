package fr.byxis.fireland.trade.skin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.byxis.fireland.core.persistence.RepositoryException;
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
        m_skins = new SkinRepository(m_database.get(), SkinTables.SKINS);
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
    void readsTheSkinsOfTheShopFile()
    {
        SkinRotation rotation = m_skins.find();
        assertEquals(List.of("AK Winter", "M4 Desert", "<gold>SCAR Été"), rotation.skins().stream().map(Skin::name).toList());
        assertEquals(new Skin(SkinTables.WINTER, "AK Winter", Material.FEATHER, 12, 200, true, false), rotation.skins().getFirst());
        assertNull(rotation.startsAt());
    }

    @Test
    void changesTheSaleOfOneSkin()
    {
        assertEquals(List.of("M4 Desert"), onSale(m_skins.setOnSale(SkinTables.WINTER, false)));
        assertEquals(List.of("AK Winter", "M4 Desert"), onSale(m_skins.setOnSale(SkinTables.WINTER, true)));
    }

    @Test
    void waitsForTheDateOfTheRotation()
    {
        m_skins.setNext(SkinTables.SUMMER, true);
        assertEquals(OptionalInt.empty(), m_skins.startIfDue(DATE));

        assertEquals(DATE, m_skins.plan(DATE).startsAt());
        assertEquals(OptionalInt.empty(), m_skins.startIfDue(DATE.minusSeconds(1)));
        assertEquals(List.of("AK Winter", "M4 Desert"), onSale(m_skins.find()));
    }

    @Test
    void replacesTheSkinsOnSaleOnce()
    {
        m_skins.setNext(SkinTables.SUMMER, true);
        m_skins.setNext(SkinTables.SUMMER, true);
        m_skins.setNext(SkinTables.DESERT, true);
        m_skins.setNext(SkinTables.WINTER, true);
        m_skins.setNext(SkinTables.WINTER, false);
        m_skins.plan(DATE.plusSeconds(60));
        m_skins.plan(DATE);

        assertEquals(OptionalInt.of(2), m_skins.startIfDue(DATE));

        SkinRotation rotation = m_skins.find();
        assertEquals(List.of("M4 Desert", "<gold>SCAR Été"), onSale(rotation));
        assertEquals(0, rotation.countNext());
        assertNull(rotation.startsAt());
        assertEquals(OptionalInt.empty(), m_skins.startIfDue(DATE));
    }

    @Test
    void keepsTheSelectionWithoutItsDate()
    {
        m_skins.setNext(SkinTables.SUMMER, true);
        m_skins.plan(DATE);
        SkinRotation rotation = m_skins.cancelDate();
        assertNull(rotation.startsAt());
        assertEquals(1, rotation.countNext());
    }

    @Test
    void keepsTheShopWhenTheNextSkinsDoNotExistAnyMore()
    {
        m_skins.setNext(SkinTables.SUMMER, true);
        m_skins.plan(DATE);
        m_skins = new SkinRepository(m_database.get(), SkinTables.SKINS.subList(0, 2));

        assertEquals(OptionalInt.of(0), m_skins.startIfDue(DATE));
        assertEquals(List.of("AK Winter", "M4 Desert"), onSale(m_skins.find()));
        assertEquals(OptionalInt.empty(), m_skins.startIfDue(DATE));
    }

    @Test
    void undoesARotationThatFailsHalfway() throws SQLException
    {
        m_skins.setNext(SkinTables.SUMMER, true);
        m_skins.plan(DATE);
        m_database.execute("CREATE TRIGGER refuse BEFORE DELETE ON trade_next_skins FOR EACH ROW"
                + " SIGNAL SQLSTATE '45000'");

        assertThrows(RepositoryException.class, () -> m_skins.startIfDue(DATE));
        assertEquals(List.of("AK Winter", "M4 Desert"), onSale(m_skins.find()));

        m_database.execute("DROP TRIGGER refuse");
        assertEquals(OptionalInt.of(1), m_skins.startIfDue(DATE));
        assertEquals(List.of("<gold>SCAR Été"), onSale(m_skins.find()));
    }
}
