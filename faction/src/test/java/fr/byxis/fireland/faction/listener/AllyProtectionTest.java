package fr.byxis.fireland.faction.listener;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.faction.FactionServer;
import fr.byxis.fireland.faction.Perk;
import java.nio.file.Path;
import java.sql.SQLException;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class AllyProtectionTest
{
    @TempDir
    private Path m_folder;

    private FactionServer m_server;
    private AllyProtection m_protection;
    private PlayerMock m_leader;
    private PlayerMock m_member;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new FactionServer(m_folder);
        m_protection = new AllyProtection(m_server.factions());
        m_leader = m_server.join("Anna");
        m_member = m_server.join("Ben");
        m_server.found(m_leader, "Loups", m_member);
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    private void stopFriendlyFire()
    {
        m_server.set(m_leader, 2, 5000);
        m_server.treasury().buy(m_leader, Perk.FRIENDLY_FIRE);
    }

    private boolean isStopped(Player _victim, Entity _direct, Player _attacker)
    {
        DamageSource source = DamageSource.builder(DamageType.GENERIC).withDirectEntity(_direct)
                .withCausingEntity(_attacker).build();
        EntityDamageByEntityEvent event =
                new EntityDamageByEntityEvent(_direct, _victim, DamageCause.ENTITY_ATTACK, source, 1);
        m_protection.onHit(event);
        return event.isCancelled();
    }

    @Test
    void theAlliesHurtEachOtherUntilTheFactionStopsIt()
    {
        assertFalse(isStopped(m_member, m_leader, m_leader));
        stopFriendlyFire();
        assertTrue(isStopped(m_member, m_leader, m_leader));
    }

    @Test
    void anArrowIsTheOneOfItsShooter()
    {
        stopFriendlyFire();
        Arrow arrow = m_leader.launchProjectile(Arrow.class);
        assertTrue(isStopped(m_member, arrow, m_leader));
    }

    @Test
    void theOthersAreNotProtected()
    {
        stopFriendlyFire();
        PlayerMock stranger = m_server.join("Carl");
        assertFalse(isStopped(m_member, stranger, stranger));
        assertFalse(isStopped(stranger, m_member, m_member));
        assertFalse(isStopped(m_leader, m_leader, m_leader));
    }
}
