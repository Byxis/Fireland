package fr.byxis.fireland.hub.nametag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.scoreboard.ScoreboardMock;

class TeamMirrorTest
{
    private static final String WOLVES = "wolves";
    private static final String BEARS = "bears";
    private static final String ANNA = "Anna";

    private final Scoreboard m_source = new ScoreboardMock();
    private final Scoreboard m_target = new ScoreboardMock();
    private Team m_wolves;

    @BeforeEach
    void setUp()
    {
        m_wolves = m_source.registerNewTeam(WOLVES);
        m_wolves.color(NamedTextColor.RED);
        m_wolves.prefix(Component.text("[W] "));
        m_wolves.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.FOR_OTHER_TEAMS);
        m_wolves.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);
        m_wolves.addEntry(ANNA);
        TeamMirror.copy(m_source, m_target, Set.of());
    }

    @Test
    void copiesEverythingAboutATeam()
    {
        Team copy = m_target.getTeam(WOLVES);

        assertEquals(NamedTextColor.RED, copy.color());
        assertEquals(Component.text("[W] "), copy.prefix());
        assertEquals(Team.OptionStatus.FOR_OTHER_TEAMS, copy.getOption(Team.Option.NAME_TAG_VISIBILITY));
        assertEquals(Team.OptionStatus.NEVER, copy.getOption(Team.Option.COLLISION_RULE));
        assertEquals(Set.of(ANNA), copy.getEntries());
    }

    @Test
    void followsTheChanges()
    {
        m_wolves.color(NamedTextColor.BLUE);
        m_wolves.removeEntry(ANNA);
        m_source.registerNewTeam(BEARS).addEntry(ANNA);

        TeamMirror.copy(m_source, m_target, Set.of());

        assertEquals(NamedTextColor.BLUE, m_target.getTeam(WOLVES).color());
        assertFalse(m_target.getTeam(WOLVES).hasEntry(ANNA));
        assertEquals(Set.of(ANNA), m_target.getTeam(BEARS).getEntries());
    }

    @Test
    void showsTheNameOfAPlayerWhoIsNear()
    {
        m_wolves.addEntry("Ben");

        TeamMirror.copy(m_source, m_target, Set.of(ANNA));

        Team near = m_target.getTeam("wolves~near");
        assertEquals(Set.of(ANNA), near.getEntries());
        assertEquals(Team.OptionStatus.ALWAYS, near.getOption(Team.Option.NAME_TAG_VISIBILITY));
        assertEquals(Team.OptionStatus.NEVER, near.getOption(Team.Option.COLLISION_RULE));
        assertEquals(NamedTextColor.RED, near.color());
        assertEquals(Set.of("Ben"), m_target.getTeam(WOLVES).getEntries());
    }

    @Test
    void hidesTheNameAgainOnceThePlayerIsFar()
    {
        TeamMirror.copy(m_source, m_target, Set.of(ANNA));

        TeamMirror.copy(m_source, m_target, Set.of());

        assertNull(m_target.getTeam("wolves~near"));
        assertEquals(Set.of(ANNA), m_target.getTeam(WOLVES).getEntries());
    }

    @Test
    void leavesATeamThatAlreadyShowsItsNames()
    {
        m_wolves.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);

        TeamMirror.copy(m_source, m_target, Set.of(ANNA));

        assertNull(m_target.getTeam("wolves~near"));
        assertEquals(Set.of(ANNA), m_target.getTeam(WOLVES).getEntries());
    }

    @Test
    void removesATeamThatDisappeared()
    {
        m_wolves.unregister();

        TeamMirror.copy(m_source, m_target, Set.of());

        assertNull(m_target.getTeam(WOLVES));
    }
}
