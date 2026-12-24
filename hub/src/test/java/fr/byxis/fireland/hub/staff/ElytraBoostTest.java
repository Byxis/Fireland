package fr.byxis.fireland.hub.staff;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ElytraBoostTest
{
    private static final double PRECISION = 0.0001;

    private ServerMock m_server;
    private PlayerMock m_player;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_player = m_server.addPlayer();
        m_player.setOp(true);
        m_player.setGliding(true);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void assertBoost(double _expected)
    {
        double before = m_player.getVelocity().length();

        new ElytraBoost().run(m_server.getOnlinePlayers());

        assertEquals(_expected, m_player.getVelocity().length() - before, PRECISION);
    }

    @Test
    void speedsUpMoreWhenSneaking()
    {
        assertBoost(0.01);

        m_player.setSneaking(true);

        assertBoost(0.1);
    }

    @Test
    void doesNothingOnTheGround()
    {
        m_player.setGliding(false);

        assertBoost(0);
    }

    @Test
    void doesNothingWithAnItemInTheHand()
    {
        m_player.getInventory().setItemInMainHand(ItemStack.of(Material.FIREWORK_ROCKET));

        assertBoost(0);
    }

    @Test
    void doesNothingWithoutThePermission()
    {
        m_player.setOp(false);

        assertBoost(0);
    }
}
