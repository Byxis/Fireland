package fr.byxis.fireland.hub;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.core.command.CommandProvider;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.mockbukkit.mockbukkit.command.MessageTarget;

/**
 * Type commands for a test, with messages where each text is the path of its key. This class contains no test.
 */
public class CommandRunner
{
    private static final String PREFIX = "prefix";

    private final CommandDispatcher<CommandSourceStack> m_dispatcher = new CommandDispatcher<>();

    /**
     * Create the runner.
     *
     * @param _commands the commands that can be typed
     */
    public CommandRunner(CommandProvider... _commands)
    {
        for (CommandProvider command : _commands)
        {
            m_dispatcher.getRoot().addChild(command.build());
        }
    }

    /**
     * Type a command.
     *
     * @param _sender  who types it
     * @param _command the command, without slash
     * @param <T>      a player or the console
     * @return the messages that the sender received since the last command
     * @throws CommandSyntaxException if the command is refused, for example without the permission
     */
    public <T extends CommandSender & MessageTarget> List<String> run(T _sender, String _command)
            throws CommandSyntaxException
    {
        m_dispatcher.execute(_command, (CommandSourceStack) Proxy.newProxyInstance(CommandRunner.class.getClassLoader(),
                new Class<?>[] {CommandSourceStack.class}, (proxy, method, arguments) -> _sender));
        return messages(_sender);
    }

    /**
     * Read the messages received by someone, and forget them.
     *
     * @param _reader the player or the console
     * @return the messages, from the oldest to the newest
     */
    public static List<String> messages(MessageTarget _reader)
    {
        List<String> messages = new ArrayList<>();
        for (Component message = _reader.nextComponentMessage(); message != null; message = _reader.nextComponentMessage())
        {
            messages.add(PlainTextComponentSerializer.plainText().serialize(message).substring(PREFIX.length()));
        }
        return messages;
    }
}
