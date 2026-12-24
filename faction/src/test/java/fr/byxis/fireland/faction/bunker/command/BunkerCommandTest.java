package fr.byxis.fireland.faction.bunker.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.faction.FactionPermission;
import fr.byxis.fireland.faction.bunker.BunkerPermission;
import fr.byxis.fireland.faction.bunker.BunkerServer;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BunkerCommandTest
{
    @TempDir
    private Path m_folder;

    private BunkerServer m_server;
    private EconomyServer m_economy;
    private PlayerMock m_leader;
    private PlayerMock m_visitor;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new BunkerServer(m_folder);
        m_economy = m_server.economy();
        m_economy.register(new BunkerCommand(m_economy.commandSupport(), m_server.factions().factions(),
                m_server.services().bunkers(), m_server.services().visits(), m_server.services().actions()));
        m_leader = m_server.join("Anna");
        m_visitor = m_server.join("Carl");
        m_economy.allow(m_leader, FactionPermission.USE);
        m_economy.allow(m_visitor, FactionPermission.USE);
        m_server.factions().found(m_leader, "Loups");
        m_server.factions().set(m_leader, 5, 0);
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    @Test
    void aMemberInvitesAVisitor() throws CommandSyntaxException
    {
        assertEquals(List.of("bunker.works.building", "bunker.entered"), m_economy.run(m_leader, "bunker"));
        assertEquals(List.of("bunker.refused.not-invited"), m_economy.run(m_visitor, "bunker join loups"));
        m_server.services().actions().invite(m_leader, m_visitor);
        assertEquals(List.of("bunker.invitation.received"), EconomyServer.read(m_visitor));
        assertEquals(List.of("bunker.entered"), m_economy.run(m_visitor, "bunker join Loups"));
        assertEquals(List.of("bunker.invitation.sent", "bunker.someone-entered"), EconomyServer.read(m_leader));
    }

    @Test
    void theStaffReadsABunker() throws CommandSyntaxException
    {
        assertThrows(CommandSyntaxException.class, () -> m_economy.run(m_visitor, "bunker info Loups"));
        m_economy.allow(m_visitor, BunkerPermission.MANAGE);

        assertEquals(List.of("bunker.info.none"), m_economy.run(m_visitor, "bunker info Loups"));
        m_economy.run(m_leader, "bunker");
        assertEquals(List.of("bunker.info.level", "bunker.info.players"),
                m_economy.run(m_visitor, "bunker info Loups"));
        assertEquals(List.of("faction.refused.no-faction"), m_economy.run(m_visitor, "bunker info"));
        assertEquals(List.of("faction.unknown"), m_economy.run(m_visitor, "bunker join Renards"));
    }

    @Test
    void theStaffChangesTheLevelOfABunkerForFree() throws CommandSyntaxException
    {
        CommandSender console = m_economy.get().getConsoleSender();
        assertThrows(CommandSyntaxException.class, () -> m_economy.run(m_leader, "bunker level set 2 Loups"));
        assertEquals(List.of("bunker.refused.no-bunker"), m_economy.run(console, "bunker level set 2 Loups"));
        m_economy.run(m_leader, "bunker");

        assertEquals(List.of("bunker.staff.level"), m_economy.run(console, "bunker level set 12 Loups"));
        assertEquals(12, m_server.bunkerOf(m_leader).level());
        assertEquals(List.of("bunker.refused.under-works"), m_economy.run(console, "bunker level add 1 Loups"));
        m_server.finishWorks();
        assertEquals(2, m_server.built().size());

        assertEquals(List.of("faction.refused.level-unknown"), m_economy.run(console, "bunker level add 2 Loups"));
        m_economy.run(console, "bunker level add 1 Loups");
        assertEquals(13, m_server.bunkerOf(m_leader).level());
        m_server.finishWorks();
        m_economy.run(console, "bunker level set 1 Loups");
        assertEquals(1, m_server.bunkerOf(m_leader).level());
        assertEquals(0, m_server.factions().factionOf(m_leader).money());
    }

    @Test
    void theStaffInvitesAVisitorForOneVisit() throws CommandSyntaxException
    {
        CommandSender console = m_economy.get().getConsoleSender();
        assertThrows(CommandSyntaxException.class, () -> m_economy.run(m_leader, "bunker invite Carl Loups"));
        assertEquals(List.of("bunker.refused.no-bunker"), m_economy.run(console, "bunker invite Carl Loups"));
        m_economy.run(m_leader, "bunker");
        assertEquals(List.of("bunker.refused.target-is-member"), m_economy.run(console, "bunker invite Anna Loups"));

        assertEquals(List.of("bunker.staff.invited"), m_economy.run(console, "bunker invite Carl Loups"));
        assertEquals(List.of("bunker.staff.invitation"), EconomyServer.read(m_visitor));
        assertEquals(List.of("bunker.entered"), m_economy.run(m_visitor, "bunker join Loups"));
        m_server.services().visits().leave(m_leader);
        assertTrue(m_server.isInBunkerWorld(m_visitor));

        m_server.services().visits().leave(m_visitor);
        EconomyServer.read(m_visitor);
        assertEquals(List.of("bunker.refused.not-invited"), m_economy.run(m_visitor, "bunker join Loups"));
    }
}
