package fr.byxis.fireland.hub.moderation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.scoreboard.Team;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class StaffNamesTest
{
    private StaffModeServer m_server;
    private StaffNames m_names;
    private PlayerMock m_ben;
    private boolean m_isFighting;

    @BeforeEach
    void setUp()
    {
        m_server = new StaffModeServer();
        m_names = new StaffNames(m_server.get().getScoreboardManager().getNewScoreboard(),
                player -> TestStates.of(player, m_isFighting));
        m_ben = m_server.join("Ben");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private Team write()
    {
        m_names.run(List.of(m_ben));
        return m_names.board().getTeam("Ben");
    }

    @Test
    void aNameIsAlwaysVisible()
    {
        Team team = write();

        assertEquals(Team.OptionStatus.ALWAYS, team.getOption(Team.Option.NAME_TAG_VISIBILITY));
        assertEquals(m_names.board().getEntryTeam("Ben"), team);
    }

    @Test
    void aNameInCombatIsRed()
    {
        m_isFighting = true;
        assertEquals(NamedTextColor.RED, write().color());
        assertEquals("\u2694 ", PlainTextComponentSerializer.plainText().serialize(write().prefix()));

        m_isFighting = false;
        assertEquals("", PlainTextComponentSerializer.plainText().serialize(write().prefix()));
    }

    @Test
    void forgetsAPlayerWhoLeft()
    {
        write();

        m_names.run(List.of());

        assertNull(m_names.board().getTeam("Ben"));
    }
}
