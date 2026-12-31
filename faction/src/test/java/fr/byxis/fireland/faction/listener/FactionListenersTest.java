package fr.byxis.fireland.faction.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.session.PlayerDataSaveEvent;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.faction.FactionColor;
import fr.byxis.fireland.faction.FactionPermission;
import fr.byxis.fireland.faction.FactionServer;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Perk;
import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.chat.SignedMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.event.Event;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class FactionListenersTest
{
    private static final String SKINS = "csp.skin.Faction";

    @TempDir
    private Path m_folder;

    private FactionServer m_server;
    private Factions m_factions;
    private Scoreboard m_scoreboard;
    private PlayerMock m_leader;
    private PlayerMock m_member;
    private int m_replayed;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new FactionServer(m_folder);
        m_factions = m_server.factions();
        m_scoreboard = m_server.economy().get().getScoreboardManager().getMainScoreboard();
        m_leader = m_server.join("Anna");
        m_member = m_server.join("Ben");
        m_server.found(m_leader, "Loups", m_member);
        NameTags names = new NameTags(m_factions, m_scoreboard);
        names.clear();
        List.of(new FactionAnnouncer(m_factions, m_server.texts()), new FactionSaveListener(m_factions),
                new FactionSkins(m_server.economy().plugin(), m_factions, SKINS), names)
                .forEach(listener -> m_server.economy().get().getPluginManager()
                        .registerEvents(listener, m_server.economy().plugin()));
        replay();
        publish(new PlayerJoinEvent(m_leader, Component.empty()));
        publish(new PlayerJoinEvent(m_member, Component.empty()));
        EconomyServer.read(m_leader);
        EconomyServer.read(m_member);
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    private void replay()
    {
        List<Event> events = m_server.economy().events().events();
        events.subList(m_replayed, events.size()).forEach(this::publish);
        m_replayed = events.size();
    }

    private void publish(Event _event)
    {
        m_server.economy().get().getPluginManager().callEvent(_event);
    }

    private Team teamOf(PlayerMock _player)
    {
        return m_scoreboard.getEntryTeam(_player.getName());
    }

    @Test
    void theSkinsComeAndGoWithTheFaction()
    {
        assertFalse(m_member.hasPermission(SKINS));
        m_server.set(m_leader, 4, 12000);
        m_server.treasury().buy(m_leader, Perk.SKINS);
        replay();
        assertTrue(m_member.hasPermission(SKINS));

        m_server.memberships().leave(m_member);
        replay();
        assertFalse(m_member.hasPermission(SKINS));
        assertTrue(m_leader.hasPermission(SKINS));

        m_server.memberships().add(m_member.getUniqueId(), m_server.factionOf(m_leader));
        replay();
        assertTrue(m_member.hasPermission(SKINS));
        m_server.memberships().disband(m_leader);
        replay();
        assertFalse(m_leader.hasPermission(SKINS));
    }

    @Test
    void theMembersSeeTheirNamesOnceItIsBought()
    {
        assertEquals("server", teamOf(m_leader).getName());
        assertEquals(Team.OptionStatus.NEVER, teamOf(m_leader).getOption(Team.Option.NAME_TAG_VISIBILITY));

        m_server.set(m_leader, 5, 6000);
        m_server.treasury().buy(m_leader, Perk.NAMES);
        replay();
        Team team = m_scoreboard.getTeam("faction_" + m_server.factionOf(m_leader).id());
        assertEquals(Set.of("Anna", "Ben"), team.getEntries());
        assertEquals(Team.OptionStatus.FOR_OTHER_TEAMS, team.getOption(Team.Option.NAME_TAG_VISIBILITY));

        m_server.economy().allow(m_leader, FactionPermission.COLOR);
        m_server.treasury().recolor(m_leader, FactionColor.AQUA);
        replay();
        assertEquals(NamedTextColor.AQUA, team.color());

        String name = team.getName();
        m_server.memberships().disband(m_leader);
        replay();
        assertEquals("server", teamOf(m_member).getName());
        assertNull(m_scoreboard.getTeam(name));
    }

    @Test
    void theChatStartsWithTheName()
    {
        m_server.set(m_leader, 3, 0);
        assertEquals("Anna: hello", chat());
        m_server.set(m_leader, 3, 0, Perk.CHAT_PREFIX);
        assertEquals("Loups > Anna: hello", chat());
    }

    private String chat()
    {
        ChatRenderer renderer = ChatRenderer.viewerUnaware(
                (source, name, message) -> Component.textOfChildren(name, Component.text(": "), message));
        Component message = Component.text("hello");
        AsyncChatEvent event = new AsyncChatEvent(true, m_leader, Set.of(), renderer, message, message,
                SignedMessage.system("hello", message));
        new FactionChatListener(m_factions).onChat(event);
        return PlainTextComponentSerializer.plainText().serialize(event.renderer()
                .render(m_leader, Component.text("Anna"), message, m_member));
    }

    @Test
    void anExclamationMarkWritesToTheFactionOnly()
    {
        m_server.set(m_leader, 3, 0, Perk.FACTION_CHAT);

        assertTrue(shortcut("! hello").isCancelled());

        assertEquals(List.of("faction.chat"), EconomyServer.read(m_member));
    }

    @Test
    void aMessageWithoutTheShortcutStaysPublic()
    {
        m_server.set(m_leader, 3, 0, Perk.FACTION_CHAT);

        assertFalse(shortcut("hello!").isCancelled());
        assertFalse(shortcut("!").isCancelled());

        assertEquals(List.of(), EconomyServer.read(m_member));
    }

    @Test
    void theShortcutNeverLeaksWhenTheFactionHasNoChat()
    {
        assertTrue(shortcut("!attack").isCancelled());

        assertEquals(List.of("faction.refused.perk-missing"), EconomyServer.read(m_leader));
    }

    private AsyncChatEvent shortcut(String _text)
    {
        Component message = Component.text(_text);
        AsyncChatEvent event = new AsyncChatEvent(true, m_leader, Set.of(), ChatRenderer.defaultRenderer(), message,
                message, SignedMessage.system(_text, message));
        new FactionChatShortcut(m_server.actions(), Runnable::run).onChat(event);
        return event;
    }

    @Test
    void everyoneLearnsTheEndButOnlyTheMembersLearnTheRest()
    {
        PlayerMock stranger = m_server.join("Carl");
        m_server.set(m_leader, 0, 2000);
        m_server.treasury().upgrade(m_leader);
        m_server.memberships().kick(m_leader, m_member.getUniqueId());
        m_server.memberships().disband(m_leader);
        replay();

        assertEquals(List.of("faction.changed.level", "faction.member.kicked", "faction.announce.disbanded"),
                EconomyServer.read(m_leader));
        assertEquals(List.of("faction.changed.level", "faction.you.kicked", "faction.announce.disbanded"),
                EconomyServer.read(m_member));
        assertEquals(List.of("faction.announce.disbanded"), EconomyServer.read(stranger));
    }

    @Test
    void aPlayerWhoWasAwayLearnsThatTheyWereKicked()
    {
        m_member.disconnect();
        m_server.memberships().kick(m_leader, m_member.getUniqueId());
        replay();
        assertEquals(List.of(), EconomyServer.read(m_member));

        publish(new PlayerJoinEvent(m_member, Component.empty()));
        assertEquals(List.of("faction.you.left"), EconomyServer.read(m_member));
        publish(new PlayerJoinEvent(m_member, Component.empty()));
        assertEquals(List.of(), EconomyServer.read(m_member));
    }

    @Test
    void theFactionsAreSavedWithThePlayers()
    {
        m_server.set(m_leader, 0, 50);
        publish(new PlayerDataSaveEvent());
        assertEquals(50, m_server.reload().findByName("Loups").orElseThrow().money());
    }
}
