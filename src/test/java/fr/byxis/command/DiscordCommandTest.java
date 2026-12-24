package fr.byxis.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.core.message.Languages;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.message.Translations;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DiscordCommandTest
{
    private final List<String> m_received = new ArrayList<>();

    private CommandSourceStack createSource()
    {
        CommandSender sender = create(CommandSender.class, (name, arguments) ->
        {
            if ("sendMessage".equals(name) && arguments[0] instanceof ComponentLike message)
            {
                m_received.add(GsonComponentSerializer.gson().serialize(message.asComponent()));
            }
            return switch (name)
            {
                case "get" -> Optional.empty();
                case "getOrDefault" -> arguments[1];
                default -> null;
            };
        });
        return create(CommandSourceStack.class, (name, arguments) -> sender);
    }

    private interface Answer
    {
        Object to(String _method, Object... _arguments);
    }

    private static <T> T create(Class<T> _type, Answer _answer)
    {
        return _type.cast(Proxy.newProxyInstance(_type.getClassLoader(), new Class<?>[] {_type}, (proxy, method, arguments) ->
        {
            if ("forEachAudience".equals(method.getName()))
            {
                ((Consumer<? super Audience>) arguments[0]).accept((Audience) proxy);
                return null;
            }
            return _answer.to(method.getName(), arguments);
        }));
    }

    @Test
    void sendsAMessageThatOpensTheDiscordLink(@TempDir Path _folder) throws CommandSyntaxException
    {
        Messages messages = new Messages(Translations.load(_folder, getClass().getClassLoader()), new Languages());
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        dispatcher.getRoot().addChild(new DiscordCommand(messages).build());

        assertEquals(1, dispatcher.execute("discord", createSource()));

        assertEquals(1, m_received.size());
        assertTrue(m_received.getFirst().contains("https://discord.gg/GagAyGEbNF"));
        assertTrue(m_received.getFirst().contains("open_url"));
    }
}
