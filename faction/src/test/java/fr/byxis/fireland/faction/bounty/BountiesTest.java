package fr.byxis.fireland.faction.bounty;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.faction.FactionPermission;
import fr.byxis.fireland.faction.FactionServer;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Refusal;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BountiesTest
{
    @TempDir
    private Path m_folder;

    private FactionServer m_server;
    private Bounties m_bounties;
    private PlayerMock m_hunter;
    private PlayerMock m_target;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new FactionServer(m_folder);
        m_bounties = load(m_server.factions());
        m_hunter = m_server.join("Anna");
        m_target = m_server.join("Ben");
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    @Test
    void theBountiesOnAPlayerAddUp()
    {
        PlayerMock other = m_server.join("Carl");
        assertEquals(Optional.empty(), m_bounties.offer(m_hunter, m_target, 300));
        assertEquals(Optional.empty(), m_bounties.offer(other, m_target, 200));
        assertEquals(500, m_bounties.amountOn(m_target.getUniqueId()));
        assertEquals(new BigDecimal("999700"), money(m_hunter));
    }

    @Test
    void theTargetsAreThePlayersWithARunningBounty()
    {
        m_bounties.offer(m_hunter, m_target, 100);
        assertEquals(Set.of(m_target.getUniqueId()), m_bounties.targets());

        m_server.wait(Duration.ofDays(14));

        assertEquals(Set.of(), m_bounties.targets());
    }

    @Test
    void theKillerReceivesEverythingOnce()
    {
        m_bounties.offer(m_target, m_hunter, 50);
        m_bounties.offer(m_hunter, m_target, 300);
        m_bounties.claim(m_hunter, m_target);
        m_bounties.claim(m_hunter, m_target);
        assertEquals(new BigDecimal("1000000"), money(m_hunter));
        assertEquals(0, m_bounties.amountOn(m_target.getUniqueId()));
        assertEquals(List.of(300L), m_server.events(BountyPaidEvent.class).stream().map(BountyPaidEvent::getAmount)
                .toList());
    }

    @Test
    void someTargetsAreRefused()
    {
        assertEquals(Optional.of(BountyMessage.REFUSED_YOURSELF), m_bounties.offer(m_hunter, m_hunter, 10));
        m_server.economy().allow(m_hunter, FactionPermission.BOUNTY_SELF);
        assertEquals(Optional.empty(), m_bounties.offer(m_hunter, m_hunter, 10));

        m_server.economy().wallet().set(m_hunter, "9");
        assertEquals(Optional.of(Refusal.POCKET_EMPTY), m_bounties.offer(m_hunter, m_target, 10));

        m_server.found(m_target, "Loups", m_hunter);
        assertEquals(Optional.of(BountyMessage.REFUSED_SAME_FACTION), m_bounties.offer(m_hunter, m_target, 5));
        assertEquals(0, m_bounties.amountOn(m_target.getUniqueId()));
    }

    @Test
    void aBountyLastsFourteenDaysAfterTheLastRaise()
    {
        m_bounties.offer(m_hunter, m_target, 100);
        m_server.wait(Duration.ofDays(13));
        m_bounties.offer(m_hunter, m_target, 100);
        m_server.wait(Duration.ofDays(14).minusSeconds(1));
        assertEquals(200, m_bounties.amountOn(m_target.getUniqueId()));
        m_server.wait(Duration.ofSeconds(1));
        assertEquals(0, m_bounties.amountOn(m_target.getUniqueId()));
        m_bounties.offer(m_hunter, m_target, 10);
        assertEquals(10, m_bounties.amountOn(m_target.getUniqueId()));
    }

    @Test
    void anAllyOrAFormerAllyIsNotPaid()
    {
        PlayerMock stranger = m_server.join("Carl");
        m_bounties.offer(stranger, m_target, 100);
        m_server.found(m_target, "Loups", m_hunter);
        assertEquals(100, claim(m_bounties));

        m_server.memberships().leave(m_hunter);
        m_server.wait(Duration.ofDays(6));
        assertEquals(100, claim(m_bounties));

        m_server.factions().saveAll();
        m_bounties.save();
        assertEquals(100, claim(load(m_server.reload())));

        m_server.wait(Duration.ofDays(1));
        assertEquals(0, claim(m_bounties));
    }

    @Test
    void theFormerAllyIsTheSameWhoeverLeft()
    {
        PlayerMock stranger = m_server.join("Carl");
        m_bounties.offer(stranger, m_target, 100);
        m_server.found(m_hunter, "Loups", m_target);
        m_server.memberships().leave(m_target);
        assertEquals(100, claim(m_bounties));

        m_server.memberships().disband(m_server.factionOf(m_hunter));
        assertEquals(100, claim(m_bounties));
    }

    @Test
    void aMemberWhoCameAfterTheDepartureIsNotAFormerAlly()
    {
        PlayerMock leader = m_server.join("Carl");
        m_server.found(leader, "Loups", m_hunter);
        m_bounties.offer(m_hunter, m_target, 100);
        m_server.memberships().leave(m_hunter);
        m_server.wait(Duration.ofHours(1));
        m_server.memberships().add(m_target.getUniqueId(), m_server.factionOf(leader));
        assertEquals(0, claim(m_bounties));
    }

    @Test
    void aCrashBringsTheLastSaveBack()
    {
        m_bounties.offer(m_hunter, m_target, 100);
        m_bounties.save();
        m_bounties.claim(m_hunter, m_target);
        assertEquals(100, load(m_server.factions()).amountOn(m_target.getUniqueId()));
        m_bounties.save();
        assertEquals(List.of(), load(m_server.factions()).all());
    }

    private long claim(Bounties _bounties)
    {
        _bounties.claim(m_hunter, m_target);
        return _bounties.amountOn(m_target.getUniqueId());
    }

    private Bounties load(Factions _factions)
    {
        EconomyServer economy = m_server.economy();
        Bounties bounties = new Bounties(new BountyRepository(economy.database().get()), economy.background(), _factions,
                m_server.rules(), economy.wallet(), economy.events(), m_server.clock(), EconomyServer.logger());
        bounties.load();
        return bounties;
    }

    private BigDecimal money(PlayerMock _player)
    {
        return m_server.economy().wallet().balance(_player);
    }
}
