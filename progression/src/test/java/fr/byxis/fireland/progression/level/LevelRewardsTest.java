package fr.byxis.fireland.progression.level;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.progression.ProgressionServer;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class LevelRewardsTest
{
    @TempDir
    private Path m_folder;

    private final List<String> m_permissions = new ArrayList<>();
    private ProgressionServer m_server;
    private PlayerMock m_player;
    private Optional<ItemStack> m_item;
    private LevelRewards m_rewards;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new ProgressionServer(m_folder);
        m_player = m_server.economy().join("Anna");
        m_item = Optional.of(ItemStack.of(Material.STONE));
        m_rewards = new LevelRewards(m_server.players(), m_server.levelFile(), id -> m_item,
                m_server.economy().wallet(), m_server.economy().tokens(),
                (player, permission) -> m_permissions.add(permission));
        m_server.levels().set(m_player, 50);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    @Test
    void givesEverythingOnce()
    {
        assertEquals(LevelRewards.Result.GIVEN, m_rewards.claim(m_player, 50));
        assertEquals(LevelRewards.Result.ALREADY_TAKEN, m_rewards.claim(m_player, 50));

        assertEquals(0, new BigDecimal(500).compareTo(m_server.economy().wallet().balance(m_player)));
        assertEquals(Optional.of(15), m_server.economy().tokens().balance(m_player.getUniqueId()));
        assertTrue(m_player.getInventory().containsAtLeast(ItemStack.of(Material.STONE), 1));
        assertEquals(Set.of(50), m_server.progress(m_player).rewards());
    }

    @Test
    void givesThePet()
    {
        m_rewards.claim(m_player, 20);

        assertEquals(List.of("fireland.pet.chien-tactique"), m_permissions);
    }

    @Test
    void refusesAHigherLevel()
    {
        assertEquals(LevelRewards.Result.TOO_LOW, m_rewards.claim(m_player, 51));
    }

    @Test
    void aFullInventoryKeepsTheReward()
    {
        for (int i = 0; i < m_player.getInventory().getStorageContents().length; i++)
        {
            m_player.getInventory().setItem(i, ItemStack.of(Material.DIRT, 64));
        }

        assertEquals(LevelRewards.Result.NO_SPACE, m_rewards.claim(m_player, 50));
        assertEquals(Set.of(), m_server.progress(m_player).rewards());
        assertEquals(LevelRewards.Result.GIVEN, m_rewards.claim(m_player, 49));
    }

    @Test
    void aMissingItemKeepsTheReward()
    {
        m_item = Optional.empty();

        assertEquals(LevelRewards.Result.UNAVAILABLE, m_rewards.claim(m_player, 50));
        assertEquals(Set.of(), m_server.progress(m_player).rewards());
    }
}
