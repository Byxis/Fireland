package fr.byxis.fireland.faction.bounty;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import fr.byxis.fireland.core.menu.ResourcePack;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.faction.FactionServer;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BountyMenuTest
{
    private static final int ADD = 12;
    private static final int LIST = 14;
    private static final int MORE_TEN = 14;
    private static final int MORE_THOUSAND = 16;
    private static final int LESS_HUNDRED = 11;
    private static final int CONFIRM = 22;
    private static final int NEXT = 50;
    private static final int PREVIOUS = 48;

    @TempDir
    private Path m_folder;

    private FactionServer m_server;
    private Bounties m_bounties;
    private BountyMenu m_menu;
    private PlayerMock m_hunter;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new FactionServer(m_folder);
        EconomyServer economy = m_server.economy();
        m_bounties = new Bounties(new BountyRepository(economy.database().get()), economy.background(),
                m_server.factions(), m_server.rules(), economy.wallet(), economy.events(), m_server.clock(),
                EconomyServer.logger());
        m_menu = new BountyMenu(m_bounties, economy.wallet(), m_server.texts());
        m_hunter = m_server.join("Anna");
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    @Test
    void theMenuPaysTheChosenAmount()
    {
        PlayerMock target = m_server.join("Ben");
        open(ADD);
        assertEquals(Set.of(), ResourcePack.missingFor(m_hunter));
        click(0);
        assertEquals(List.of(), EconomyServer.icon(m_hunter, CONFIRM));
        click(MORE_THOUSAND);
        click(MORE_TEN);
        click(LESS_HUNDRED);
        assertEquals(Set.of(), ResourcePack.missingFor(m_hunter));
        EconomyServer.read(target);
        EconomyServer.read(m_hunter);
        click(CONFIRM);
        assertFalse(EconomyServer.hasMenu(m_hunter));
        assertEquals(910, m_bounties.amountOn(target.getUniqueId()));
        assertEquals(List.of("bounty.offer.done"), EconomyServer.read(m_hunter));
        assertEquals(List.of("bounty.offer.received"), EconomyServer.read(target));

        open(LIST);
        assertEquals(Set.of(), ResourcePack.missingFor(m_hunter));
        assertEquals(List.of("bounty.menu.player", "bounty.menu.amount", "bounty.menu.end"),
                EconomyServer.icon(m_hunter, 0));
    }

    @Test
    void aHiddenPlayerIsNotInTheList()
    {
        m_hunter.hidePlayer(MockBukkit.createMockPlugin(), m_server.join("Ben"));
        open(ADD);

        assertEquals(List.of("bounty.menu.empty"), EconomyServer.icon(m_hunter, CONFIRM));
    }

    @Test
    void theAmountStaysBetweenZeroAndThePocket()
    {
        PlayerMock target = m_server.join("Ben");
        m_server.economy().wallet().set(m_hunter, "25.50");
        open(ADD);
        click(0);
        click(MORE_THOUSAND);
        click(CONFIRM);
        assertEquals(25, m_bounties.amountOn(target.getUniqueId()));
    }

    @Test
    void theReaderAndTheirFactionAreNotInTheList()
    {
        m_server.found(m_hunter, "Loups", m_server.join("Ben"));
        open(ADD);
        assertEquals(List.of("bounty.menu.empty"), EconomyServer.icon(m_hunter, CONFIRM));
        assertEquals(List.of(), EconomyServer.icon(m_hunter, 0));
    }

    @Test
    void aLongListHasPages()
    {
        for (int number = 0; number < 11; number++)
        {
            m_bounties.offer(m_hunter, m_server.join("Player" + number), 10 + number);
        }
        open(LIST);
        assertEquals(10, EconomyServer.countIcons(m_hunter, "bounty.menu.player"));
        click(NEXT);
        assertEquals(1, EconomyServer.countIcons(m_hunter, "bounty.menu.player"));
        assertEquals(List.of("economy.previous-page"), EconomyServer.icon(m_hunter, PREVIOUS));
    }

    @Test
    void aDeathPaysTheKillerAndTellsEveryone()
    {
        PlayerMock target = m_server.join("Ben");
        PlayerMock witness = m_server.join("Carl");
        m_bounties.offer(witness, target, 100);
        BountyListener listener = new BountyListener(m_bounties, m_server.economy().messages());
        listener.onDeath(new PlayerDeathEvent(target,
                DamageSource.builder(DamageType.EXPLOSION).withCausingEntity(m_hunter).withDirectEntity(m_hunter).build(),
                List.of(), 0, 0, 0, 0, Component.empty(), false));
        assertEquals(0, m_bounties.amountOn(target.getUniqueId()));
        List.of(m_hunter, target, witness).forEach(EconomyServer::read);
        listener.onPaid(m_server.events(BountyPaidEvent.class).getFirst());
        assertEquals(List.of("bounty.paid.killer"), EconomyServer.read(m_hunter));
        assertEquals(List.of("bounty.paid.target"), EconomyServer.read(target));
        assertEquals(List.of("bounty.paid.everyone"), EconomyServer.read(witness));
    }

    private void open(int _button)
    {
        m_menu.open(m_hunter, clicked ->
        {
        });
        click(_button);
    }

    private void click(int _slot)
    {
        EconomyServer.click(m_hunter, _slot, ClickType.LEFT);
    }
}
