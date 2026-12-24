package fr.byxis.fireland.survival.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.TestMessages;
import java.time.InstantSource;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class FightRefereeTest
{
    private static final Fight REFUSED = new Fight(false, false, 9, 10);

    private Fight m_fight = REFUSED;
    private PlayerMock m_attacker;
    private PlayerMock m_victim;
    private FightReferee m_referee;

    @BeforeEach
    void setUp()
    {
        ServerMock server = MockBukkit.mock();
        m_attacker = server.addPlayer("Anna");
        m_victim = server.addPlayer("Ben");
        m_referee = new FightReferee(new FightRules(10), (attacker, victim) -> m_fight,
                new RefusalNotices(TestMessages.create(), InstantSource.system()));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void aRefusedHitIsExplainedToTheAttackerOnly()
    {
        assertTrue(m_referee.refuses(m_attacker, m_victim));

        assertNotNull(m_attacker.nextComponentMessage());
        assertNull(m_victim.nextComponentMessage());
    }

    @Test
    void anAllowedHitGoesOn()
    {
        m_fight = new Fight(false, false, 10, 10);

        assertFalse(m_referee.refuses(m_attacker, m_victim));
        assertNull(m_attacker.nextComponentMessage());
    }

    @Test
    void theSameHitIsExplainedAgainToWhoComesBack()
    {
        m_referee.refuses(m_attacker, m_victim);
        m_attacker.nextComponentMessage();

        m_referee.forget(m_attacker);
        m_referee.refuses(m_attacker, m_victim);

        assertNotNull(m_attacker.nextComponentMessage());
    }

    @Test
    void onlyAHitBetweenTwoPlayersCanBeRefused()
    {
        assertFalse(m_referee.refuses(null, m_victim));
        assertFalse(m_referee.refuses(m_victim, m_victim));
        assertFalse(m_referee.refuses(m_attacker, m_victim.getWorld().spawnEntity(m_victim.getLocation(), EntityType.ZOMBIE)));
        assertFalse(m_referee.refuses(m_victim.getWorld().spawnEntity(m_victim.getLocation(), EntityType.ZOMBIE), m_victim));
    }
}
