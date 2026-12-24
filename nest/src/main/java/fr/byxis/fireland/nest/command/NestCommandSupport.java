package fr.byxis.fireland.nest.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.expedition.Expedition;
import fr.byxis.fireland.nest.expedition.ExpeditionService;
import fr.byxis.fireland.nest.file.NestReading;
import fr.byxis.fireland.nest.file.Nests;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.io.IOException;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;

/**
 * What the parts of the command share: the argument that names a nest, and the answers. A command that names an existing nest
 * succeeds even when there was nothing to do, as before, because the map can read the result of its command blocks.
 */
class NestCommandSupport
{
    private static final String NEST = "nest";
    private static final int FAILURE = 0;

    private final CommandSupport m_support;
    private final Nests m_nests;
    private final ExpeditionService m_expeditions;
    private final Logger m_logger;

    NestCommandSupport(CommandSupport _support, Nests _nests, ExpeditionService _expeditions, Logger _logger)
    {
        this.m_support = _support;
        this.m_nests = _nests;
        this.m_expeditions = _expeditions;
        this.m_logger = _logger;
    }

    CommandSupport common()
    {
        return m_support;
    }

    RequiredArgumentBuilder<CommandSourceStack, String> nestArgument()
    {
        return Commands.argument(NEST, StringArgumentType.word()).suggests((context, builder) ->
        {
            m_nests.readings().keySet().stream().filter(id -> id.startsWith(builder.getRemainingLowerCase()))
                    .forEach(builder::suggest);
            return builder.buildFuture();
        });
    }

    static String nestOf(CommandContext<CommandSourceStack> _context)
    {
        return StringArgumentType.getString(_context, NEST);
    }

    static TagResolver name(String _nest)
    {
        return Placeholder.unparsed(NEST, _nest);
    }

    /**
     * Find a nest that works. The one of the group inside stays the same until the group leaves, even if its file changed.
     *
     * @param _id its identifier
     * @return the nest, or empty if it does not exist or if its file has a mistake
     */
    Optional<Nest> find(String _id)
    {
        return m_expeditions.in(_id).map(Expedition::nest).or(() -> m_nests.find(_id));
    }

    /**
     * Do something with the named nest, or tell the sender why it does not work.
     *
     * @param _context the typed command
     * @param _action  what to do
     * @return the result of the command
     */
    int withNest(CommandContext<CommandSourceStack> _context, BiConsumer<CommandSender, Nest> _action)
    {
        String id = nestOf(_context);
        CommandSender sender = _context.getSource().getSender();
        Optional<Nest> nest = find(id);
        if (nest.isPresent())
        {
            _action.accept(sender, nest.get());
            return Command.SINGLE_SUCCESS;
        }
        if (!m_nests.readings().containsKey(id))
        {
            error(sender, NestCommandMessage.UNKNOWN_NEST, id);
        }
        tellMistakes(sender, id);
        return FAILURE;
    }

    /**
     * Do something with the file of the named nest, even with a mistake inside.
     *
     * @param _context the typed command
     * @param _action  what to do
     * @return the result of the command
     */
    int withFile(CommandContext<CommandSourceStack> _context, FileAction _action)
    {
        String id = nestOf(_context);
        CommandSender sender = _context.getSource().getSender();
        if (!m_nests.readings().containsKey(id))
        {
            error(sender, NestCommandMessage.UNKNOWN_NEST, id);
            return FAILURE;
        }
        return run(sender, id, _action);
    }

    int run(CommandSender _sender, String _nest, FileAction _action)
    {
        try
        {
            _action.run(_sender, _nest);
            return Command.SINGLE_SUCCESS;
        }
        catch (IOException e)
        {
            m_logger.log(Level.SEVERE, "Could not change the file of the nest " + _nest, e);
            error(_sender, NestCommandMessage.FILE_ERROR, _nest);
            return FAILURE;
        }
    }

    void tellMistakes(CommandSender _sender, String _nest)
    {
        NestReading reading = m_nests.readings().get(_nest);
        if (reading != null)
        {
            reading.mistakes().forEach(mistake -> error(_sender, NestCommandMessage.BROKEN, _nest,
                    Placeholder.unparsed("mistake", mistake)));
        }
    }

    void tellWarnings(CommandSender _sender, String _nest)
    {
        m_nests.readings().get(_nest).warnings().forEach(warning -> info(_sender, NestCommandMessage.WARNING, _nest,
                Placeholder.unparsed("warning", warning)));
    }

    void info(CommandSender _sender, NestCommandMessage _message, String _nest, TagResolver... _values)
    {
        m_support.messages().info(_sender, _message, TagResolver.resolver(_values), name(_nest));
    }

    void success(CommandSender _sender, NestCommandMessage _message, String _nest, TagResolver... _values)
    {
        m_support.messages().success(_sender, _message, TagResolver.resolver(_values), name(_nest));
    }

    void error(CommandSender _sender, NestCommandMessage _message, String _nest, TagResolver... _values)
    {
        m_support.messages().error(_sender, _message, TagResolver.resolver(_values), name(_nest));
    }

    /** A change of the file of a nest. */
    @FunctionalInterface
    interface FileAction
    {
        void run(CommandSender _sender, String _nest) throws IOException;
    }
}
