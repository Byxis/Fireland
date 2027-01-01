package fr.byxis.fireland.hub.sidebar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandRunner;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.player.MemoryHubPlayers;
import fr.byxis.fireland.survival.stealth.Stealth;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.scoreboard.ScoreboardMock;

class SidebarsTest
{
    private static final int LINES = 9;

    private final List<RecordingScoreboard> m_screens = new ArrayList<>();
    private final Scoreboard m_main = new ScoreboardMock();
    private final MemoryHubPlayers m_players = new MemoryHubPlayers();
    private PlayerMock m_anna;
    private Sidebars m_sidebars;

    @BeforeEach
    void setUp()
    {
        m_anna = MockBukkit.mock().addPlayer("Anna");
        m_players.connect(m_anna.getUniqueId(), "Anna");
        m_sidebars = new Sidebars(new ScoreboardManager()
        {
            @Override
            public Scoreboard getMainScoreboard()
            {
                return m_main;
            }

            @Override
            public Scoreboard getNewScoreboard()
            {
                m_screens.add(new RecordingScoreboard(new ScoreboardMock()));
                return m_screens.getLast().get();
            }
        }, player -> m_main, player -> Set.of(), player -> content(), TestMessages.create(), m_players.store());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private static SidebarContent content()
    {
        return new SidebarContent(new SidebarContent.Money(BigDecimal.ONE, Optional.of(1), 1),
                new SidebarContent.Body(Optional.empty(), Duration.ZERO, false, 20),
                new Stealth(100, false, false, false), false, () -> "rank", 1);
    }

    private void join()
    {
        m_sidebars.onJoin(new PlayerJoinEvent(m_anna, Component.empty()));
    }

    @Test
    void keepsOneBoardUntilThePlayerLeaves()
    {
        join();
        m_sidebars.run(List.of(m_anna));
        assertEquals(1, m_screens.size());
        assertEquals(LINES, m_screens.getFirst().lines().size());
        assertTrue(m_screens.getFirst().isShown());

        Scoreboard first = m_anna.getScoreboard();
        m_sidebars.onQuit(new PlayerQuitEvent(m_anna, Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));
        join();
        assertNotSame(first, m_anna.getScoreboard());
    }

    @Test
    void followsTheCommandButKeepsTheTeams() throws CommandSyntaxException
    {
        m_anna.addAttachment(MockBukkit.createMockPlugin(), HubPermission.SIDEBAR_TOGGLE.path(), true);
        CommandRunner commands = new CommandRunner(
                new SidebarCommand(new CommandSupport(TestMessages.create(), null), m_players.store()));
        join();

        assertEquals(List.of("sidebar.hidden"), commands.run(m_anna, "sidebar"));
        m_main.registerNewTeam("server").addEntry("Anna");
        m_sidebars.run(List.of(m_anna));

        assertFalse(m_screens.getFirst().isShown());
        assertTrue(m_players.store().find(m_anna.getUniqueId()).orElseThrow().isSidebarHidden());
        assertTrue(m_anna.getScoreboard().getTeam("server").hasEntry("Anna"));

        assertEquals(List.of("sidebar.shown"), commands.run(m_anna, "sidebar"));
        m_sidebars.run(List.of(m_anna));
        assertTrue(m_screens.getFirst().isShown());

        commands.run(m_anna, "sidebar");
        assertTrue(m_players.readSaved(m_anna.getUniqueId()).isSidebarHidden());
    }
}
