package fr.byxis.fireland.common.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.CommandContextBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.core.permission.PermissionNode;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.core.player.PlayerRepository;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class CommandSupportTest
{
    private ServerMock m_server;
    private PlayerMock m_player;
    private CommandSupport m_support;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_player = m_server.addPlayer("Player");
        m_support = new CommandSupport(TestMessages.create(), new PlayerDirectory(new PlayerRepository(null)
        {
            @Override
            public List<KnownPlayer> findAll()
            {
                return List.of(new KnownPlayer(new UUID(0, 1), "Absent"));
            }
        }));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private static CommandSourceStack source(CommandSender _sender)
    {
        return (CommandSourceStack) Proxy.newProxyInstance(CommandSupportTest.class.getClassLoader(),
                new Class<?>[] {CommandSourceStack.class}, (proxy, method, arguments) -> _sender);
    }

    private boolean isAllowed(PermissionNode... _permissions)
    {
        return CommandSupport.requires(_permissions).test(source(m_player));
    }

    @Test
    void allowsACommandWithAnyOfItsPermissions()
    {
        m_player.addAttachment(MockBukkit.createMockPlugin(), Node.SEE.path(), true);

        assertTrue(isAllowed(Node.SEE, Node.CHANGE));
        assertFalse(isAllowed(Node.CHANGE));
        assertFalse(isAllowed());
    }

    @Test
    void signsAChangeWithThePlayerButNotWithTheConsole()
    {
        assertEquals(m_player.getUniqueId(), CommandSupport.author(m_player));
        assertNull(CommandSupport.author(m_server.getConsoleSender()));
    }

    private String run(CommandSender _sender, Function<CommandContext<CommandSourceStack>, Optional<?>> _command,
            String _typed) throws CommandSyntaxException
    {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        StringBuilder found = new StringBuilder();
        dispatcher.register(Commands.literal("test").then(CommandSupport.playerArgument().executes(context ->
        {
            _command.apply(context).ifPresent(found::append);
            return Command.SINGLE_SUCCESS;
        })));
        dispatcher.execute("test " + _typed, source(_sender));
        return found.toString();
    }

    private String said(PlayerMock _player)
    {
        Component message = _player.nextComponentMessage();
        return message == null ? "" : PlainTextComponentSerializer.plainText().serialize(message);
    }

    @Test
    void findsAKnownPlayerWhoIsNotConnected() throws CommandSyntaxException
    {
        assertEquals("Absent", run(m_player, context -> m_support.findKnown(context).map(KnownPlayer::name), "absent"));
        assertEquals("", said(m_player));
    }

    @Test
    void tellsThatNobodyHasThisName() throws CommandSyntaxException
    {
        assertEquals("", run(m_player, m_support::findKnown, "Nobody"));
        assertTrue(said(m_player).contains("command.unknown-player"));
    }

    @Test
    void findsOnlyAConnectedPlayer() throws CommandSyntaxException
    {
        assertEquals("Player", run(m_player, context -> m_support.findConnected(context).map(Player::getName), "Player"));
        assertEquals("", run(m_player, m_support::findConnected, "Absent"));
        assertTrue(said(m_player).contains("command.not-connected"));
    }

    @Test
    void suggestsTheConnectedPlayersInAnyCase()
    {
        m_server.addPlayer("Plague");
        m_server.addPlayer("Other");

        assertEquals(List.of("Plague", "Player"), suggest(m_player));
    }

    private static List<String> suggest(CommandSender _sender)
    {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        dispatcher.register(Commands.literal("test").then(CommandSupport.playerArgument()));
        return dispatcher.getCompletionSuggestions(dispatcher.parse("test pLa", source(_sender))).join()
                .getList().stream().map(Suggestion::getText).toList();
    }

    @Test
    void aHiddenPlayerIsOnlyKnownToThoseWhoSeeThem() throws CommandSyntaxException
    {
        PlayerMock hidden = m_server.addPlayer("Plague");
        m_player.hidePlayer(MockBukkit.createMockPlugin(), hidden);

        assertEquals(List.of("Player"), suggest(m_player));
        assertEquals("", run(m_player, m_support::findConnected, "Plague"));
        assertTrue(said(m_player).contains("command.not-connected"));
        assertEquals(List.of("Plague", "Player"), suggest(m_server.getConsoleSender()));
        assertEquals("Plague",
                run(m_server.getConsoleSender(), context -> m_support.findConnected(context).map(Player::getName), "Plague"));
    }

    @Test
    void refusesTheConsoleForACommandOfThePlayers()
    {
        AtomicReference<Player> found = new AtomicReference<>();

        m_support.runForPlayer(context(m_server.getConsoleSender()), found::set);
        assertNull(found.get());

        m_support.runForPlayer(context(m_player), found::set);
        assertEquals(m_player, found.get());
    }

    private static CommandContext<CommandSourceStack> context(CommandSender _sender)
    {
        return new CommandContextBuilder<>(new CommandDispatcher<CommandSourceStack>(), source(_sender), null, 0).build("");
    }

    private enum Node implements PermissionNode
    {
        SEE,
        CHANGE;

        @Override
        public String path()
        {
            return "fireland.test." + name().toLowerCase(Locale.ROOT);
        }

        @Override
        public PermissionDefault defaultValue()
        {
            return PermissionDefault.FALSE;
        }

        @Override
        public String description()
        {
            return name();
        }
    }
}
