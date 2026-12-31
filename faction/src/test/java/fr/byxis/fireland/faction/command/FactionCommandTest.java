package fr.byxis.fireland.faction.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.faction.FactionPermission;
import fr.byxis.fireland.faction.FactionServer;
import fr.byxis.fireland.faction.Perk;
import fr.byxis.fireland.faction.Role;
import fr.byxis.fireland.faction.menu.FactionMenu;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class FactionCommandTest
{
    @TempDir
    private Path m_folder;

    private FactionServer m_server;
    private EconomyServer m_economy;
    private PlayerMock m_leader;
    private PlayerMock m_member;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new FactionServer(m_folder);
        m_economy = m_server.economy();
        m_economy.register(new FactionCommand(m_economy.commandSupport(), m_server.factions(), m_server.memberships(),
                m_server.treasury(), m_server.rules(), m_server.actions(), new FactionMenu(m_server.factions(),
                        m_server.rules(), m_server.actions(), m_server.texts()), m_server.texts()));
        m_leader = join("Anna");
        m_member = join("Ben");
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    private PlayerMock join(String _name)
    {
        PlayerMock player = m_server.join(_name);
        m_economy.allow(player, FactionPermission.USE);
        return player;
    }

    private Role role(PlayerMock _player)
    {
        return m_server.factionOf(_player).roleOf(_player.getUniqueId()).orElseThrow();
    }

    @Test
    void aFactionLivesFromItsCreationToItsEnd() throws CommandSyntaxException
    {
        m_economy.run(m_leader, "faction create Éclaireurs");
        assertEquals(List.of("faction.invitation.sent"), m_economy.run(m_leader, "faction invite Ben"));
        assertEquals(List.of("faction.invitation.received"), EconomyServer.read(m_member));
        m_economy.run(m_member, "faction join eclaireurs");
        assertEquals(List.of("faction.money.deposited"), m_economy.run(m_member, "faction deposit 1500"));
        assertEquals(List.of("faction.member.role"), m_economy.run(m_leader, "faction promote Ben"));
        assertEquals(List.of("faction.member.role"), m_economy.run(m_leader, "faction demote Ben"));
        m_economy.run(m_leader, "faction rename Renards");
        assertEquals("Renards", m_server.factionOf(m_member).name());

        m_economy.run(m_leader, "faction disband");
        assertTrue(m_server.factions().findByName("Renards").isPresent());
        m_server.accept();
        assertTrue(m_server.factions().findByName("Renards").isEmpty());
    }

    @Test
    void theLeadershipAsksForAConfirmation() throws CommandSyntaxException
    {
        m_server.found(m_leader, "Loups", m_member);
        m_economy.run(m_leader, "faction promote Ben");
        assertFalse(m_server.isAsking());

        m_economy.run(m_leader, "faction promote Ben");
        assertEquals(Role.MODERATOR, role(m_member));
        m_server.accept();
        assertEquals(Role.LEADER, role(m_member));
        assertEquals(Role.MODERATOR, role(m_leader));
    }

    @Test
    void aMemberCannotStartTheEndOfTheFaction() throws CommandSyntaxException
    {
        m_server.found(m_leader, "Loups", m_member);

        assertEquals(List.of("faction.refused.not-allowed"), m_economy.run(m_member, "faction disband"));
        assertFalse(m_server.isAsking());
    }

    @ParameterizedTest
    @ValueSource(strings = {"deposit -5", "deposit 0", "deposit ten", "withdraw 1.5", "deposit", "perk", "list 0"})
    void aWrongAmountIsNotACommand(String _command)
    {
        assertThrows(CommandSyntaxException.class, () -> m_economy.run(m_leader, "faction " + _command));
    }

    @Test
    void anUnknownNameHasAClearAnswer() throws CommandSyntaxException
    {
        m_server.found(m_leader, "Loups");

        assertEquals(List.of("faction.unknown"), m_economy.run(m_leader, "faction info Ours"));
        assertEquals(List.of("faction.unknown"), m_economy.run(m_member, "faction join Ours"));
        assertEquals(List.of("faction.unknown-perk"), m_economy.run(m_leader, "faction perk fly"));
        assertEquals(List.of("command.unknown-player"), m_economy.run(m_leader, "faction kick Nobody"));
        assertEquals(List.of("faction.refused.no-faction"), m_economy.run(m_member, "faction leave"));
        assertEquals(List.of("faction.refused.no-faction"), m_economy.run(m_member, "faction"));
    }

    @Test
    void theCommandChecksTheLevelOfAPerk() throws CommandSyntaxException
    {
        m_server.found(m_leader, "Loups");
        m_server.set(m_leader, 0, 2000);
        assertEquals(List.of("faction.refused.perk-level-too-low"),
                m_economy.run(m_leader, "faction perk chat-prefix"));

        m_economy.run(m_leader, "faction upgrade");
        assertEquals(1, m_server.factionOf(m_leader).level());
        m_server.set(m_leader, 3, 2000);
        m_economy.run(m_leader, "faction perk chat-prefix");
        assertTrue(m_server.factionOf(m_leader).owns(Perk.CHAT_PREFIX));
    }

    @Test
    void theInformationShowsOnlyTheRolesThatExist() throws CommandSyntaxException
    {
        m_server.found(m_leader, "Loups", m_member);

        assertEquals(List.of("faction.info.title", "faction.info.created", "faction.info.members", "faction.info.money",
                "faction.info.role", "faction.info.role"), m_economy.run(m_member, "faction info loups"));
    }

    @Test
    void theFactionChatIsBoughtAndStaysBetweenMembers() throws CommandSyntaxException
    {
        assertEquals(List.of("faction.refused.no-faction"), m_economy.run(m_member, "faction chat hello"));
        m_server.found(m_leader, "Loups");
        m_economy.run(m_leader, "faction invite Ben");
        m_economy.run(m_member, "faction join Loups");
        assertEquals(List.of("faction.refused.perk-missing"), m_economy.run(m_leader, "faction chat hello"));

        m_server.set(m_leader, 3, 3000);
        m_economy.run(m_leader, "faction perk faction-chat");
        PlayerMock stranger = join("Carl");
        EconomyServer.read(m_leader);
        EconomyServer.read(m_member);
        EconomyServer.read(stranger);

        assertEquals(List.of("faction.chat"), m_economy.run(m_leader, "faction chat <red>hello"));
        assertEquals(List.of("faction.chat"), EconomyServer.read(m_member));
        assertTrue(EconomyServer.read(stranger).isEmpty());
    }

    @Test
    void theListHasPages() throws CommandSyntaxException
    {
        assertEquals(List.of("faction.list.empty"), m_economy.run(m_leader, "faction list"));
        for (int number = 1; number <= 6; number++)
        {
            m_server.found(join("Player" + number), "Faction" + number);
        }

        List<String> first = m_economy.run(m_leader, "faction list");
        assertEquals(7, first.size());
        assertEquals("faction.list.next", first.getLast().trim());
        List<String> last = m_economy.run(m_leader, "faction list 9");
        assertEquals(List.of("faction.list.title", "faction.list.line", "faction.list.previous"),
                last.stream().map(String::trim).toList());
    }

    @Test
    void onlyTheStaffHelpsAFaction() throws CommandSyntaxException
    {
        m_server.found(m_leader, "Loups");
        assertThrows(CommandSyntaxException.class, () -> m_economy.run(m_leader, "faction admin disband Loups"));

        PlayerMock staff = join("Staff");
        m_economy.allow(staff, FactionPermission.MANAGE);
        assertEquals(List.of("faction.staff.done"), m_economy.run(staff, "faction admin add Ben Loups"));
        assertEquals(List.of("faction.refused.leader-stays"), m_economy.run(staff, "faction admin kick Anna"));
        assertEquals(List.of("faction.staff.done"), m_economy.run(staff, "faction admin promote Ben"));
        assertEquals(Role.LEADER, role(m_member));
        assertEquals(List.of("faction.refused.leader-stays"), m_economy.run(staff, "faction admin demote Ben"));
        m_economy.run(staff, "faction admin promote Anna");
        m_economy.run(staff, "faction admin promote Ben");
        assertEquals(Role.MODERATOR, role(m_leader));
        assertEquals(List.of("faction.staff.done"), m_economy.run(staff, "faction admin demote Anna"));
        assertEquals(Role.MEMBER, role(m_leader));
        assertEquals(List.of("faction.staff.done"), m_economy.run(staff, "faction admin kick Anna"));

        m_economy.run(staff, "faction admin disband Loups");
        m_server.accept();
        assertEquals(List.of("faction.staff.done"), EconomyServer.read(staff));
        assertTrue(m_server.factions().all().isEmpty());
    }

    @Test
    void theStaffChangesTheMoneyAndTheLevel() throws CommandSyntaxException
    {
        m_server.found(m_leader, "Loups");
        CommandSender console = m_economy.get().getConsoleSender();
        int maximum = m_server.rules().levelOf(m_server.factionOf(m_leader)).money();

        assertEquals(List.of("faction.staff.deposited"), m_economy.run(console, "faction admin deposit 100 Loups"));
        assertEquals(100, m_server.factionOf(m_leader).money());
        m_economy.run(console, "faction admin deposit 1000000 Loups");
        assertEquals(maximum, m_server.factionOf(m_leader).money());
        assertEquals(List.of("faction.refused.treasury-full"),
                m_economy.run(console, "faction admin deposit 1 Loups"));
        assertEquals(List.of("faction.staff.done"), m_economy.run(console, "faction admin withdraw 100 Loups"));
        assertEquals(List.of("faction.refused.treasury-empty"),
                m_economy.run(console, "faction admin withdraw 1000000 Loups"));

        assertEquals(List.of("faction.staff.done"), m_economy.run(console, "faction admin level add 2 Loups"));
        assertEquals(2, m_server.factionOf(m_leader).level());
        assertEquals(maximum - 100, m_server.factionOf(m_leader).money());
        m_economy.run(console, "faction admin level set 0 Loups");
        assertEquals(0, m_server.factionOf(m_leader).level());
        assertEquals(List.of("faction.refused.level-unknown"),
                m_economy.run(console, "faction admin level set 100 Loups"));
        assertEquals(List.of("faction.refused.level-unknown"),
                m_economy.run(console, "faction admin level add 2147483647 Loups"));
        assertEquals(List.of("faction.unknown"), m_economy.run(console, "faction admin deposit 5 Ours"));
    }

    @Test
    void theConsoleDisbandsWithoutConfirmation() throws CommandSyntaxException
    {
        m_server.found(m_leader, "Loups");

        assertEquals(List.of("faction.staff.done"),
                m_economy.run(m_economy.get().getConsoleSender(), "faction admin disband Loups"));
        assertTrue(m_server.factions().all().isEmpty());
    }
}
