package fr.byxis.fireland.hub.moderation.sheet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.common.task.Background;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import fr.byxis.fireland.hub.HubSchema;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class AwayChangesTest
{
    private final UUID m_other = new UUID(0, 2);
    private final Logger m_logger = Logger.getAnonymousLogger();
    private ItemStack m_nothing;
    private ItemStack m_diamond;
    private ItemStack m_emerald;
    private Database m_database;
    private AwayChangeRepository m_repository;
    private AwayChanges m_changes;
    private PlayerMock m_ben;

    @BeforeEach
    void setUp() throws SQLException
    {
        ServerMock server = MockBukkit.mock();
        m_logger.setUseParentHandlers(false);
        m_nothing = ItemStack.empty();
        m_diamond = ItemStack.of(Material.DIAMOND, 3);
        m_emerald = ItemStack.of(Material.EMERALD);
        m_ben = server.addPlayer("Ben");
        m_database = TestDatabase.create();
        HubSchema.migrate(new MigrationRunner(m_database, m_logger));
        m_repository = new AwayChangeRepository(m_database);
        m_changes = restart();
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
        MockBukkit.unmock();
    }

    private AwayChanges restart()
    {
        AwayChanges changes = new AwayChanges(m_repository, new Background(Runnable::run, Runnable::run, m_logger), m_logger);
        changes.load();
        return changes;
    }

    private UUID ben()
    {
        return m_ben.getUniqueId();
    }

    @Test
    void readsTheFileWithTheChanges()
    {
        m_changes.write(ben(), 0, m_diamond, m_nothing);

        assertTrue(m_changes.read(ben(), 0, m_diamond).isEmpty());
        assertEquals(m_emerald, m_changes.read(ben(), 1, m_emerald));
    }

    @Test
    void appliesTheChangesOnce()
    {
        m_ben.getInventory().setItem(0, m_diamond);
        m_changes.write(ben(), 0, m_diamond, m_nothing);
        m_changes.write(ben(), 4, m_nothing, m_emerald);

        m_changes.apply(m_ben);
        assertTrue(new CarriedItems(m_ben).at(0).isEmpty());
        assertEquals(m_emerald, m_ben.getInventory().getItem(4));

        m_ben.getInventory().setItem(4, null);
        m_changes.apply(m_ben);
        assertTrue(new CarriedItems(m_ben).at(4).isEmpty());
    }

    @Test
    void keepsTheItemThatIsNotTheExpectedOne()
    {
        m_ben.getInventory().setItem(0, m_emerald);
        m_changes.write(ben(), 0, m_diamond, m_nothing);

        m_changes.apply(m_ben);

        assertEquals(m_emerald, m_ben.getInventory().getItem(0));
    }

    @Test
    void anItemGivenBackLeavesNoChange()
    {
        m_changes.write(ben(), 0, m_diamond, m_nothing);
        m_changes.write(ben(), 0, m_diamond, m_diamond);

        m_changes.save();

        assertEquals(List.of(), m_repository.load());
    }

    @Test
    void aSavedChangeSurvivesARestart()
    {
        m_changes.write(ben(), 0, m_diamond, m_nothing);
        m_changes.write(ben(), 1, m_nothing, m_emerald);
        m_changes.save();

        AwayChanges restarted = restart();

        assertTrue(restarted.read(ben(), 0, m_diamond).isEmpty());
        assertEquals(m_emerald, restarted.read(ben(), 1, m_nothing));
    }

    @Test
    void aCrashBeforeTheSaveOfAConnectionKeepsTheChange()
    {
        m_changes.write(ben(), 0, m_diamond, m_nothing);
        m_changes.save();

        m_changes.apply(m_ben);

        assertTrue(restart().read(ben(), 0, m_diamond).isEmpty());
    }

    @Test
    void anAppliedChangeLeavesTheDatabaseWithTheNextSave()
    {
        m_changes.write(ben(), 0, m_diamond, m_nothing);
        m_changes.save();

        m_changes.apply(m_ben);
        m_changes.save();

        assertEquals(List.of(), m_repository.load());
    }

    @Test
    void aSlotWithAnUnreadableChangeIsClosed()
    {
        m_repository.save(List.of(new StoredChange(ben(), 0, new byte[] {1}, null)));

        AwayChanges changes = restart();

        assertFalse(changes.isReadable(ben(), 0));
        assertTrue(changes.isReadable(ben(), 1));
        assertTrue(changes.isReadable(m_other, 0));
    }

    @Test
    void anUnreadableChangeStaysInTheDatabase()
    {
        m_repository.save(List.of(new StoredChange(ben(), 0, new byte[] {1}, null)));

        AwayChanges changes = restart();
        changes.write(ben(), 1, m_nothing, m_emerald);
        changes.save();

        assertEquals(2, m_repository.load().size());
    }
}
