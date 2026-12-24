package fr.byxis.fireland.nest.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.nest.entry.NestFrames;
import fr.byxis.fireland.nest.expedition.ExpeditionService;
import fr.byxis.fireland.nest.file.NestEditor;
import fr.byxis.fireland.nest.file.NestPlace;
import fr.byxis.fireland.nest.file.Nests;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.math.Position;
import java.io.IOException;
import java.util.List;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;

/**
 * What changes the files of the nests, and the frames that open them.
 */
class FileCommands
{
    private static final int REACH = 5;

    private final NestCommandSupport m_support;
    private final Nests m_nests;
    private final NestEditor m_editor;
    private final ExpeditionService m_expeditions;
    private final NestFrames m_frames;

    FileCommands(NestCommandSupport _support, Nests _nests, NestEditor _editor, ExpeditionService _expeditions,
            NestFrames _frames)
    {
        this.m_support = _support;
        this.m_nests = _nests;
        this.m_editor = _editor;
        this.m_expeditions = _expeditions;
        this.m_frames = _frames;
    }

    List<LiteralArgumentBuilder<CommandSourceStack>> build()
    {
        return List.of(
                Commands.literal("create").then(m_support.nestArgument().executes(this::create)),
                Commands.literal("remove").then(m_support.nestArgument()
                        .executes(context -> m_support.withFile(context, this::askToRemove))
                        .then(Commands.literal("confirm")
                                .executes(context -> m_support.withFile(context, this::remove)))),
                Commands.literal("open").then(m_support.nestArgument()
                        .executes(context -> m_support.withFile(context, this::open))),
                Commands.literal("close").then(m_support.nestArgument()
                        .executes(context -> m_support.withFile(context, this::close))),
                Commands.literal("frame").then(m_support.nestArgument().executes(this::markFrame)),
                Commands.literal("reload").executes(this::reload),
                buildSet());
    }

    private LiteralArgumentBuilder<CommandSourceStack> buildSet()
    {
        LiteralArgumentBuilder<CommandSourceStack> set = Commands.literal("set");
        for (NestPlace place : NestPlace.values())
        {
            set.then(Commands.literal(place.word())
                    .then(Commands.argument("x", DoubleArgumentType.doubleArg())
                            .then(Commands.argument("y", DoubleArgumentType.doubleArg())
                                    .then(Commands.argument("z", DoubleArgumentType.doubleArg())
                                            .then(m_support.nestArgument().executes(context -> move(context, place)))))));
        }
        return set;
    }

    private int create(CommandContext<CommandSourceStack> _context)
    {
        String id = NestCommandSupport.nestOf(_context);
        CommandSender sender = _context.getSource().getSender();
        if (!NestEditor.isValidName(id))
        {
            m_support.error(sender, NestCommandMessage.INVALID_NAME, id);
            return 0;
        }
        if (m_nests.readings().containsKey(id))
        {
            m_support.error(sender, NestCommandMessage.ALREADY_EXISTS, id);
            return 0;
        }
        return m_support.run(sender, id, (author, nest) ->
        {
            m_editor.create(nest);
            tellSaved(author, NestCommandMessage.SAVED, nest);
        });
    }

    private void askToRemove(CommandSender _sender, String _nest)
    {
        ClickEvent click = ClickEvent.runCommand("/essaim remove " + _nest + " confirm");
        m_support.info(_sender, NestCommandMessage.REMOVE_CONFIRM, _nest, Placeholder.styling("confirm", click));
    }

    private void remove(CommandSender _sender, String _nest) throws IOException
    {
        if (m_expeditions.in(_nest).isPresent())
        {
            m_support.error(_sender, NestCommandMessage.OCCUPIED, _nest);
            return;
        }
        m_editor.remove(_nest);
        m_support.success(_sender, NestCommandMessage.REMOVED, _nest);
    }

    private void open(CommandSender _sender, String _nest) throws IOException
    {
        m_editor.setOpen(_nest, true);
        tellSaved(_sender, NestCommandMessage.OPENED, _nest);
    }

    /**
     * Close a nest. The group goes out first, so a file that cannot be written never keeps it inside.
     *
     * @param _sender who closes it
     * @param _nest   the identifier of the nest
     * @throws IOException if the file cannot be read or written
     */
    private void close(CommandSender _sender, String _nest) throws IOException
    {
        m_expeditions.close(_nest);
        m_editor.setOpen(_nest, false);
        m_support.success(_sender, NestCommandMessage.CLOSED, _nest);
    }

    private int move(CommandContext<CommandSourceStack> _context, NestPlace _place)
    {
        m_support.common().runForPlayer(_context, player -> m_support.withFile(_context, (sender, nest) ->
        {
            m_editor.move(nest, _place, Position.fine(DoubleArgumentType.getDouble(_context, "x"),
                    DoubleArgumentType.getDouble(_context, "y"), DoubleArgumentType.getDouble(_context, "z")),
                    player.getWorld().getName());
            tellSaved(sender, NestCommandMessage.SAVED, nest);
        }));
        return Command.SINGLE_SUCCESS;
    }

    private int markFrame(CommandContext<CommandSourceStack> _context)
    {
        m_support.common().runForPlayer(_context,
                player -> m_support.withFile(_context, (sender, nest) -> markFrame(player, nest)));
        return Command.SINGLE_SUCCESS;
    }

    private void markFrame(Player _player, String _nest)
    {
        if (_player.getTargetEntity(REACH) instanceof ItemFrame frame)
        {
            m_frames.mark(frame, _nest);
            m_support.success(_player, NestCommandMessage.FRAME_MARKED, _nest);
        }
        else
        {
            m_support.error(_player, NestCommandMessage.NO_FRAME, _nest);
        }
    }

    private int reload(CommandContext<CommandSourceStack> _context)
    {
        CommandSender sender = _context.getSource().getSender();
        m_nests.reload();
        int amount = m_nests.readings().size();
        m_support.common().messages().success(sender, NestCommandMessage.RELOADED,
                Placeholders.number("amount", amount), Placeholders.number("broken", amount - m_nests.all().size()));
        m_nests.readings().keySet().forEach(nest -> m_support.tellMistakes(sender, nest));
        return Command.SINGLE_SUCCESS;
    }

    private void tellSaved(CommandSender _sender, NestCommandMessage _message, String _nest)
    {
        if (m_nests.find(_nest).isPresent())
        {
            m_support.success(_sender, _message, _nest);
        }
        else
        {
            m_support.success(_sender, NestCommandMessage.SAVED, _nest);
            m_support.tellMistakes(_sender, _nest);
        }
    }
}
