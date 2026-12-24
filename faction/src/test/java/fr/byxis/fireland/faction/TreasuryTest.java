package fr.byxis.fireland.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.faction.event.FactionChangedEvent;
import fr.byxis.fireland.faction.event.PerkBoughtEvent;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class TreasuryTest
{
    private static final Optional<Refusal> DONE = Optional.empty();

    @TempDir
    private Path m_folder;

    private FactionServer m_server;
    private Treasury m_treasury;
    private PlayerMock m_leader;
    private PlayerMock m_member;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new FactionServer(m_folder);
        m_treasury = m_server.treasury();
        m_leader = m_server.join("Leader");
        m_member = m_server.join("Member");
        m_server.found(m_leader, "Loups", m_member);
        m_server.economy().wallet().set(m_member, "5000");
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    @Test
    void whatDoesNotFitStaysInThePocket()
    {
        assertEquals(DONE, m_treasury.deposit(m_member, 1500));
        assertEquals(DONE, m_treasury.deposit(m_member, 1500));

        assertEquals(2000, m_server.factionOf(m_member).money());
        assertEquals("3000", balance(m_member));
        assertEquals(Optional.of(Refusal.TREASURY_FULL), m_treasury.deposit(m_member, 1));
    }

    @Test
    void aDepositNeedsTheMoney()
    {
        m_server.economy().wallet().set(m_member, "99.99");

        assertEquals(Optional.of(Refusal.POCKET_EMPTY), m_treasury.deposit(m_member, 100));
        assertEquals(0, m_server.factionOf(m_member).money());
        assertThrows(IllegalArgumentException.class, () -> m_treasury.deposit(m_member, -5));
        assertThrows(IllegalArgumentException.class, () -> m_treasury.withdraw(m_leader, 0));
    }

    @Test
    void onlyTheLeaderWithdraws()
    {
        m_server.set(m_leader, 0, 500);
        m_server.economy().wallet().set(m_leader, "0");

        assertEquals(Optional.of(Refusal.NOT_ALLOWED), m_treasury.withdraw(m_member, 100));
        assertEquals(Optional.of(Refusal.TREASURY_EMPTY), m_treasury.withdraw(m_leader, 501));
        assertEquals(DONE, m_treasury.withdraw(m_leader, 500));
        assertEquals("500", balance(m_leader));
        assertEquals(0, m_server.factionOf(m_leader).money());
    }

    @Test
    void aWithdrawalThatThePocketRefusesChangesNothing()
    {
        m_server.set(m_leader, 0, 500);
        m_server.economy().wallet().breakDown();

        assertEquals(Optional.of(Refusal.POCKET_FULL), m_treasury.withdraw(m_leader, 500));
        assertEquals(500, m_server.factionOf(m_leader).money());
    }

    @Test
    void aLevelCostsTheWholeTreasury()
    {
        m_server.set(m_leader, 0, 1999);
        assertEquals(Optional.of(Refusal.TREASURY_EMPTY), m_treasury.upgrade(m_leader));
        m_server.set(m_leader, 0, 2000);
        assertEquals(Optional.of(Refusal.NOT_ALLOWED), m_treasury.upgrade(m_member));

        assertEquals(DONE, m_treasury.upgrade(m_leader));
        assertEquals(1, m_server.factionOf(m_leader).level());
        assertEquals(0, m_server.factionOf(m_leader).money());
        assertEquals(0, m_server.events(FactionChangedEvent.class).getLast().getBefore().level());

        m_server.set(m_leader, 11, 100000);
        assertEquals(Optional.of(Refusal.LAST_LEVEL), m_treasury.upgrade(m_leader));
    }

    @Test
    void aPerkIsBoughtOnceAtItsLevel()
    {
        m_server.set(m_leader, 1, 2000);
        assertEquals(Optional.of(Refusal.PERK_LEVEL_TOO_LOW), m_treasury.buy(m_leader, Perk.CHAT_PREFIX));
        m_server.set(m_leader, 3, 1999);
        assertEquals(Optional.of(Refusal.TREASURY_EMPTY), m_treasury.buy(m_leader, Perk.CHAT_PREFIX));
        m_server.set(m_leader, 3, 5000);
        assertEquals(Optional.of(Refusal.NOT_ALLOWED), m_treasury.buy(m_member, Perk.CHAT_PREFIX));

        assertEquals(DONE, m_treasury.buy(m_leader, Perk.CHAT_PREFIX));
        assertEquals(3000, m_server.factionOf(m_leader).money());
        assertEquals(Perk.CHAT_PREFIX, m_server.events(PerkBoughtEvent.class).getLast().getPerk());
        assertTrue(m_server.factionOf(m_leader).hasFriendlyFire());
        assertEquals(Optional.of(Refusal.PERK_OWNED), m_treasury.buy(m_leader, Perk.CHAT_PREFIX));
    }

    @Test
    void theFriendlyFirePerkProtectsAtOnceAndCanBeTurnedOff()
    {
        UUID leader = m_leader.getUniqueId();
        UUID member = m_member.getUniqueId();
        m_server.set(m_leader, 2, 5000);
        assertEquals(Optional.of(Refusal.PERK_MISSING), m_treasury.toggleFriendlyFire(m_leader));
        assertFalse(m_server.factions().areAllies(leader, member));

        m_treasury.buy(m_leader, Perk.FRIENDLY_FIRE);
        assertTrue(m_server.factions().areAllies(leader, member));
        assertFalse(m_server.factions().areAllies(leader, leader));
        assertFalse(m_server.factions().areAllies(leader, UUID.randomUUID()));
        assertFalse(m_server.factions().areAllies(UUID.randomUUID(), UUID.randomUUID()));

        assertEquals(Optional.of(Refusal.NOT_ALLOWED), m_treasury.toggleFriendlyFire(m_member));
        assertEquals(DONE, m_treasury.toggleFriendlyFire(m_leader));
        assertFalse(m_server.factions().areAllies(leader, member));
    }

    @Test
    void aRefusedNameIsNotPaid()
    {
        PlayerMock other = m_server.join("Other");
        m_server.found(other, "Ours");
        m_server.set(m_leader, 0, 999);

        assertEquals(Optional.of(Refusal.NAME_TAKEN), m_treasury.rename(m_leader, "OURS"));
        assertEquals(Optional.of(Refusal.NAME_UNCHANGED), m_treasury.rename(m_leader, "loups"));
        assertEquals(Optional.of(Refusal.NAME_INVALID), m_treasury.rename(m_leader, "?"));
        assertEquals(Optional.of(Refusal.TREASURY_EMPTY), m_treasury.rename(m_leader, "Renards"));
        assertEquals(999, m_server.factionOf(m_leader).money());
    }

    @Test
    void aNewNameCostsHalfOfTheMaximumAndFreesTheOldOne()
    {
        m_server.set(m_leader, 0, 1500);

        assertEquals(DONE, m_treasury.rename(m_leader, "Renards"));
        assertEquals(500, m_server.factionOf(m_leader).money());
        assertEquals("Loups", m_server.events(FactionChangedEvent.class).getLast().getBefore().name());
        assertTrue(m_server.factions().findByName("Loups").isEmpty());
        assertEquals(m_server.factionOf(m_leader), m_server.factions().findByName("renards").orElseThrow());
    }

    @Test
    void theColorNeedsAPaidRank()
    {
        assertEquals(Optional.of(Refusal.COLOR_LOCKED), m_treasury.recolor(m_leader, FactionColor.AQUA));
        m_server.economy().allow(m_leader, FactionPermission.COLOR);
        assertEquals(DONE, m_treasury.recolor(m_leader, FactionColor.AQUA));
        assertEquals(FactionColor.AQUA, m_server.factionOf(m_leader).color());
    }

    @Test
    void theGainOfAZoneStopsAtTheMaximum()
    {
        int faction = m_server.factionOf(m_leader).id();

        assertEquals(1500, m_treasury.give(faction, 1500));
        assertEquals(500, m_treasury.give(faction, 1500));
        assertEquals(0, m_treasury.give(99, 1500));
        assertEquals(DONE, m_treasury.spend(faction, 2000));
        assertEquals(Optional.of(Refusal.TREASURY_EMPTY), m_treasury.spend(faction, 1));
        assertEquals(Optional.of(Refusal.NO_FACTION), m_treasury.spend(99, 1));
    }

    private String balance(PlayerMock _player)
    {
        return m_server.economy().wallet().balance(_player).toPlainString();
    }
}
