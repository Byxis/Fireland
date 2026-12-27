package fr.byxis.fireland.survival.thirst;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class SprintBlockTest
{
    private static final double SPRINT_SPEED = 1.3;
    private static final double PRECISION = 0.000_001;

    private final NamespacedKey m_key = new NamespacedKey("fireland", "thirst_sprint");
    private final Map<UUID, Boolean> m_thirsty = new HashMap<>();
    private final SprintBlock m_block = new SprintBlock(player -> m_thirsty.getOrDefault(player, false), m_key);
    private PlayerMock m_player;

    @BeforeEach
    void setUp()
    {
        ServerMock server = MockBukkit.mock();
        m_player = server.addPlayer("Anna");
        m_player.setGameMode(GameMode.SURVIVAL);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void run()
    {
        m_block.run(List.of(m_player));
    }

    private void thirsty(boolean _isThirsty)
    {
        m_thirsty.put(m_player.getUniqueId(), _isThirsty);
    }

    private AttributeModifier slowdown()
    {
        return m_player.getAttribute(Attribute.MOVEMENT_SPEED).getModifier(m_key);
    }

    @Test
    void bringsTheSprintOfAThirstyPlayerBackToTheSpeedOfAWalk()
    {
        thirsty(true);
        m_player.setSprinting(true);

        run();
        run();

        assertEquals(AttributeModifier.Operation.MULTIPLY_SCALAR_1, slowdown().getOperation());
        assertEquals(1, SPRINT_SPEED * (1 + slowdown().getAmount()), PRECISION);
    }

    @Test
    void keepsTheRealHungerOfAThirstyPlayer()
    {
        thirsty(true);
        m_player.setSprinting(true);
        m_player.setFoodLevel(17);

        run();

        assertEquals(17, m_player.getFoodLevel());
    }

    @Test
    void doesNotSlowTheWalk()
    {
        thirsty(true);
        m_player.setSprinting(true);
        run();
        m_player.setSprinting(false);

        run();

        assertNull(slowdown());
    }

    @Test
    void letsAPlayerSprintAgainOnceTheyDrank()
    {
        thirsty(true);
        m_player.setSprinting(true);
        run();
        assertNotNull(slowdown());
        thirsty(false);

        run();

        assertNull(slowdown());
    }

    @Test
    void leavesTheStaffInCreative()
    {
        thirsty(true);
        m_player.setSprinting(true);
        m_player.setGameMode(GameMode.CREATIVE);

        run();

        assertNull(slowdown());
    }
}
