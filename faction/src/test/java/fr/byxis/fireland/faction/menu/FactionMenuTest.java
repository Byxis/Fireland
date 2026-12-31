package fr.byxis.fireland.faction.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuCard;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.ResourcePack;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.faction.FactionColor;
import fr.byxis.fireland.faction.FactionPermission;
import fr.byxis.fireland.faction.FactionServer;
import fr.byxis.fireland.faction.Perk;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class FactionMenuTest
{
    private static final int LEAVE = 8;
    private static final int MEMBERS = 26;
    private static final int MONEY = 30;
    private static final int UPGRADES = 35;
    private static final int LEVEL = 22;
    private static final int COLOR = 40;
    private static final int BACK = 45;
    private static final int SHIELD = 10;
    private static final int PREFIX = 16;

    @TempDir
    private Path m_folder;

    private FactionServer m_server;
    private FactionMenu m_menu;
    private PlayerMock m_leader;
    private PlayerMock m_member;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new FactionServer(m_folder);
        m_menu = new FactionMenu(m_server.factions(), m_server.rules(), m_server.actions(), m_server.texts());
        m_leader = m_server.join("Anna");
        m_member = m_server.join("Ben");
        m_server.found(m_leader, "Loups", m_member);
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    @Test
    void theClicksMoveTheMoney()
    {
        m_menu.open(m_leader);
        EconomyServer.click(m_leader, MONEY, ClickType.LEFT);
        EconomyServer.click(m_leader, MONEY, ClickType.SHIFT_LEFT);
        assertEquals(1100, m_server.factionOf(m_leader).money());

        EconomyServer.click(m_leader, MONEY, ClickType.RIGHT);
        EconomyServer.click(m_leader, MONEY, ClickType.SHIFT_RIGHT);
        assertEquals(0, m_server.factionOf(m_leader).money());
    }

    @Test
    void aPlayerWithoutFactionHasNoMenu()
    {
        PlayerMock stranger = m_server.join("Carl");
        m_menu.open(stranger);

        assertFalse(EconomyServer.hasMenu(stranger));
        assertEquals(List.of("faction.refused.no-faction"), EconomyServer.read(stranger));
    }

    @Test
    void theBarrierLeavesOrDisbands()
    {
        m_menu.open(m_member);
        assertEquals(List.of("faction.menu.leave"), EconomyServer.icon(m_member, LEAVE));
        EconomyServer.click(m_member, LEAVE, ClickType.LEFT);
        assertEquals(1, m_server.factionOf(m_leader).members().size());

        m_menu.open(m_leader);
        assertEquals(List.of("faction.menu.disband"), EconomyServer.icon(m_leader, LEAVE));
        EconomyServer.click(m_leader, LEAVE, ClickType.LEFT);
        assertTrue(m_server.isAsking());
    }

    @Test
    void aRefusedDisbandComesBackToTheMenu()
    {
        m_menu.open(m_leader);
        EconomyServer.click(m_leader, LEAVE, ClickType.LEFT);
        assertFalse(EconomyServer.hasMenu(m_leader));

        m_server.refuse();

        assertEquals(List.of("faction.menu.disband"), EconomyServer.icon(m_leader, LEAVE));
    }

    @Test
    void theMembersAreListedFromTheLeader()
    {
        m_member.disconnect();
        m_menu.open(m_leader);
        EconomyServer.click(m_leader, MEMBERS, ClickType.LEFT);

        assertEquals(Set.of(), ResourcePack.missingFor(m_leader));
        assertEquals(List.of("faction.members.online", "faction.role.leader", "faction.members.since"),
                EconomyServer.icon(m_leader, 0));
        assertEquals("faction.members.offline", EconomyServer.icon(m_leader, 1).getFirst());
        EconomyServer.click(m_leader, BACK, ClickType.LEFT);
        assertEquals("faction.menu.money", EconomyServer.icon(m_leader, MONEY).getFirst());
    }

    @Test
    void aHiddenMemberLooksAway()
    {
        m_leader.hidePlayer(MockBukkit.createMockPlugin(), m_member);
        m_menu.open(m_leader);
        EconomyServer.click(m_leader, MEMBERS, ClickType.LEFT);

        assertEquals("faction.members.offline", EconomyServer.icon(m_leader, 1).getFirst());
    }

    @Test
    void theLeaderBuysALevelAndAPerk()
    {
        m_server.set(m_leader, 0, 2000);
        m_menu.open(m_leader);
        EconomyServer.click(m_leader, UPGRADES, ClickType.LEFT);
        EconomyServer.click(m_leader, LEVEL, ClickType.LEFT);
        assertEquals(1, m_server.factionOf(m_leader).level());

        m_server.set(m_leader, 3, 2000);
        EconomyServer.click(m_leader, PREFIX, ClickType.LEFT);
        assertTrue(m_server.factionOf(m_leader).owns(Perk.CHAT_PREFIX));
        assertEquals(List.of("faction.perk.chat-prefix.name", "faction.perk.chat-prefix.about",
                "faction.perk.chat-prefix.details", "faction.upgrades.owned"), EconomyServer.icon(m_leader, PREFIX));
    }

    @Test
    void theShieldTurnsTheProtectionOnAndOff()
    {
        m_server.set(m_leader, 2, 5000);
        m_menu.open(m_leader);
        EconomyServer.click(m_leader, UPGRADES, ClickType.LEFT);
        EconomyServer.click(m_leader, SHIELD, ClickType.LEFT);
        assertFalse(m_server.factionOf(m_leader).hasFriendlyFire());
        assertEquals("faction.upgrades.toggle-off", EconomyServer.icon(m_leader, SHIELD).getLast());

        EconomyServer.click(m_leader, SHIELD, ClickType.LEFT);
        assertTrue(m_server.factionOf(m_leader).hasFriendlyFire());
        assertEquals("faction.upgrades.toggle-on", EconomyServer.icon(m_leader, SHIELD).getLast());
    }

    @Test
    void theLastLevelHasNoPrice()
    {
        m_server.set(m_leader, 11, 100000);
        m_menu.open(m_leader);
        EconomyServer.click(m_leader, UPGRADES, ClickType.LEFT);

        assertEquals(List.of("faction.upgrades.last"), EconomyServer.icon(m_leader, LEVEL));
    }

    @Test
    void theLeaderChoosesAColor()
    {
        m_server.economy().allow(m_leader, FactionPermission.COLOR);
        m_menu.open(m_leader);
        EconomyServer.click(m_leader, UPGRADES, ClickType.LEFT);
        EconomyServer.click(m_leader, COLOR, ClickType.LEFT);
        EconomyServer.click(m_leader, 19, ClickType.LEFT);

        assertEquals(FactionColor.DARK_RED, m_server.factionOf(m_leader).color());
    }

    @Test
    void theResourcePackHasTheDrawings()
    {
        m_server.economy().allow(m_leader, FactionPermission.COLOR);
        m_menu.open(m_leader);
        assertEquals(Set.of(), ResourcePack.missingFor(m_leader));

        for (int slot : new int[]{UPGRADES, COLOR})
        {
            EconomyServer.click(m_leader, slot, ClickType.LEFT);
            assertEquals(Set.of(), ResourcePack.missingFor(m_leader));
        }
    }

    @Test
    void anotherPartAddsItsButton()
    {
        m_menu.addButton(22, new MenuCard(18, 3, 2), (player, faction) -> MenuButton.decoration(
                MenuIcon.of(Material.STONE, Component.text(faction.name()))));
        m_menu.open(m_member);

        assertEquals(List.of("Loups"), EconomyServer.icon(m_member, 22));
    }
}
