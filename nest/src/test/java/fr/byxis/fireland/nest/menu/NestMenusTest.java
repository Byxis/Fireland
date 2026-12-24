package fr.byxis.fireland.nest.menu;

import static fr.byxis.fireland.economy.EconomyServer.click;
import static fr.byxis.fireland.economy.EconomyServer.hasMenu;
import static fr.byxis.fireland.economy.EconomyServer.icon;
import static fr.byxis.fireland.economy.EconomyServer.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.menu.ResourcePack;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.nest.NestServer;
import fr.byxis.fireland.nest.TestNests;
import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.entry.EntryMessages;
import fr.byxis.fireland.nest.expedition.Expedition;
import fr.byxis.fireland.nest.file.NestFiles;
import fr.byxis.fireland.nest.file.NestInstaller;
import fr.byxis.fireland.nest.file.NestReader;
import fr.byxis.fireland.nest.file.Nests;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class NestMenusTest
{
    private static final Nest CRYPT = TestNests.nest("crypte");
    private static final int START = 10;
    private static final int INVITE = 13;
    private static final int LEAVE = 16;
    private static final int BLOOD_MOON = 16;

    @TempDir
    private Path m_folder;
    private NestServer m_server;
    private NestMenu m_menu;
    private PlayerMock m_anna;
    private PlayerMock m_ben;
    private Expedition m_group;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new NestServer();
        Messages messages = m_server.economy().messages();
        EntryMessages refusals = new EntryMessages(messages, m_server.items());
        m_menu = new NestMenu(m_server.expeditions(),
                new InviteMenu(m_server.doorway(), m_server.links(), m_server.economy().players(), messages),
                new DifficultyMenu(m_server.expeditions(), TestNests.SETTINGS, m_server.links(), refusals, messages),
                refusals, messages);
        m_anna = m_server.joinInside("Anna");
        m_ben = m_server.joinInside("Ben");
        m_group = m_server.open(CRYPT, m_anna, m_ben);
        read(m_anna);
        read(m_ben);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    @Test
    void onlyTheLeaderCanStartAndInvite()
    {
        m_menu.open(m_ben, m_group);
        assertEquals(Set.of(), ResourcePack.missingFor(m_ben));

        assertEquals(List.of(), icon(m_ben, START));
        assertEquals(List.of(), icon(m_ben, INVITE));
        assertEquals(List.of("nest.menu.leave"), icon(m_ben, LEAVE));
        assertEquals(List.of("nest.menu.members", "nest.menu.leader", "nest.menu.member"), icon(m_ben, 4));
    }

    @Test
    void theLeaderChoosesTheDifficulty()
    {
        m_menu.open(m_anna, m_group);
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
        click(m_anna, START, ClickType.LEFT);
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
        assertEquals("nest.difficulty.escape", icon(m_anna, START).getFirst());

        click(m_anna, START, ClickType.LEFT);

        assertEquals(Optional.of(Difficulty.ESCAPE), m_group.difficulty());
        assertFalse(hasMenu(m_anna));
    }

    @Test
    void theBloodMoonIsCheckedAtTheClick()
    {
        m_menu.open(m_anna, m_group);
        click(m_anna, START, ClickType.LEFT);
        assertTrue(icon(m_anna, BLOOD_MOON).contains("nest.difficulty.wait-for-moon"));

        click(m_anna, BLOOD_MOON, ClickType.LEFT);
        assertEquals(Expedition.State.HALL, m_group.state());
        assertEquals(List.of("nest.refused.message"), read(m_anna));

        m_server.setBloodMoon(true);
        click(m_anna, BLOOD_MOON, ClickType.LEFT);
        assertEquals(Optional.of(Difficulty.BLOOD_MOON), m_group.difficulty());
    }

    @Test
    void aFormerLeaderCannotStart()
    {
        m_menu.open(m_anna, m_group);
        click(m_anna, START, ClickType.LEFT);
        m_server.expeditions().remove(m_anna);

        click(m_anna, START, ClickType.LEFT);

        assertEquals(Expedition.State.HALL, m_group.state());
    }

    @Test
    void theLeaderInvitesTheConnectedMembersOfTheFaction()
    {
        PlayerMock carl = m_server.join("Carl");
        PlayerMock dina = m_server.join("Dina");
        dina.disconnect();
        m_menu.open(m_anna, m_group);
        click(m_anna, INVITE, ClickType.LEFT);
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
        assertEquals("nest.invite.click", icon(m_anna, 0).get(1));
        assertEquals("nest.invite.away", icon(m_anna, 1).get(1));
        assertEquals(List.of(), icon(m_anna, 2));

        click(m_anna, 0, ClickType.LEFT);
        click(m_anna, 1, ClickType.LEFT);

        assertEquals(List.of("nest.invitation.received"), read(carl));
        assertEquals(List.of("nest.invitation.sent"), read(m_anna));
    }

    @Test
    void theButtonToLeaveFollowsTheDifficulty()
    {
        m_server.expeditions().start(m_group, Difficulty.DEADLY_EMBRACE);
        read(m_anna);
        m_menu.open(m_anna, m_group);
        click(m_anna, LEAVE, ClickType.LEFT);
        assertEquals(List.of("nest.refused.message"), read(m_anna));

        m_server.expeditions().finish("crypte");
        m_menu.open(m_anna, m_group);
        click(m_anna, LEAVE, ClickType.LEFT);
        assertEquals(m_server.overworld(), m_anna.getWorld());
        assertFalse(hasMenu(m_anna));
    }

    @Test
    void theCalendarShowsEveryNestAndTheRewardOfThePlayer()
    {
        Logger logger = Logger.getAnonymousLogger();
        NestInstaller installer = new NestInstaller(m_folder, m_folder.resolve("essaim.yml"));
        installer.install();
        Nests nests = new Nests(new NestFiles(installer.folder(), new NestReader(item -> true, monster -> true)),
                logger);
        CalendarMenu calendar = new CalendarMenu(nests, m_server.expeditions(), m_server.rewards(), TestNests.SETTINGS,
                m_server.economy().messages(), m_server.clock());
        int slot = nests.all().indexOf(nests.find("laboratoire").orElseThrow());

        m_server.expeditions().close("crypte");
        Expedition group = m_server.open(TestNests.nest("laboratoire"), m_anna);
        calendar.open(m_anna, click ->
        {
        });
        assertEquals(Set.of(), ResourcePack.missingFor(m_anna));
        assertEquals(List.of("nest.calendar.nest", "nest.calendar.occupied", "nest.calendar.rating",
                "nest.calendar.tokens", "nest.calendar.reward-due"), icon(m_anna, slot));

        m_server.expeditions().start(group, Difficulty.ESCAPE);
        m_server.expeditions().finish("laboratoire");
        m_server.expeditions().close("laboratoire");
        calendar.open(m_anna, click ->
        {
        });
        assertEquals(List.of("nest.calendar.nest", "nest.calendar.open", "nest.calendar.rating",
                "nest.calendar.tokens", "nest.calendar.reward-later"), icon(m_anna, slot));
        assertTrue(nests.find("soute-du-porte-avion").isEmpty(), "This nest is not finished");
        assertEquals(NestInstaller.SHIPPED.size() - 1, nests.all().size());
    }
}
