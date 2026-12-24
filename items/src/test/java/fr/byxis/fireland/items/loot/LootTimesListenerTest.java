package fr.byxis.fireland.items.loot;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codisimus.plugins.phatloots.PhatLoot;
import com.codisimus.plugins.phatloots.PhatLootChest;
import com.codisimus.plugins.phatloots.PhatLoots;
import fr.byxis.fireland.core.session.PlayerDataSaveEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class LootTimesListenerTest
{
    @TempDir
    private Path m_folder;

    private ServerMock m_server;
    private PhatLoot m_loot;
    private Path m_times;

    @BeforeEach
    void setUp() throws IOException
    {
        m_server = MockBukkit.mock();
        PhatLoots.plugin = (PhatLoots) m_server.getPluginManager().loadPlugin(PhatLoots.class, new Object[0]);
        PhatLoots.logger = PhatLoots.plugin.getLogger();
        PhatLoots.dataFolder = m_folder.toString();
        Files.createDirectories(m_folder.resolve("LootTables"));
        m_times = Files.createDirectories(m_folder.resolve("LootTimes")).resolve("Garbage.properties");
        m_loot = new PhatLoot("Garbage");
        m_loot.hours = 1;
        PhatLoots.addPhatLoot(m_loot);
    }

    @AfterEach
    void tearDown()
    {
        PhatLoots.removePhatLoot(m_loot);
        MockBukkit.unmock();
    }

    @Test
    void savesTheLootedChestsWithTheInventories()
    {
        PhatLootChest chest = PhatLootChest.getChest(m_server.addSimpleWorld("world").getBlockAt(1, 2, 3));
        m_loot.setTime(m_server.addPlayer("Anna"), chest);
        assertFalse(Files.exists(m_times));

        new LootTimesListener().onSave(new PlayerDataSaveEvent());

        assertTrue(Files.exists(m_times));
    }
}
