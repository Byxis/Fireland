package fr.byxis.fireland.link;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.survival.combat.Fight;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class PlayerFightsTest
{
    private final Set<Player> m_sheltered = new HashSet<>();
    private boolean m_areAllies;
    private Player m_attacker;
    private Player m_victim;
    private PlayerFights m_fights;

    @BeforeEach
    void setUp()
    {
        ServerMock server = MockBukkit.mock();
        m_attacker = server.addPlayer("Anna");
        m_victim = server.addPlayer("Ben");
        Map<Player, Integer> levels = Map.of(m_attacker, 12, m_victim, 7);
        m_fights = new PlayerFights(levels::get, (first, second) -> m_areAllies, m_sheltered::contains);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void theLevelsKeepTheirOwner()
    {
        assertEquals(new Fight(false, false, 12, 7), m_fights.between(m_attacker, m_victim));
    }

    @Test
    void oneShelteredPlayerIsEnough()
    {
        m_sheltered.add(m_attacker);
        assertEquals(new Fight(true, false, 12, 7), m_fights.between(m_attacker, m_victim));

        m_sheltered.clear();
        m_sheltered.add(m_victim);
        assertEquals(new Fight(true, false, 12, 7), m_fights.between(m_attacker, m_victim));
    }

    @Test
    void theAlliesAreTold()
    {
        m_areAllies = true;

        assertEquals(new Fight(false, true, 12, 7), m_fights.between(m_attacker, m_victim));
    }
}
