package fr.byxis.fireland.nest.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import fr.byxis.fireland.nest.expedition.ExpeditionService;
import fr.byxis.fireland.nest.expedition.NestWorld;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.math.Position;
import java.util.List;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;

/**
 * What the command blocks of the map ask for: the end, the side mission, the reset and the blocks. Their syntax never changes.
 */
class MapCommands
{
    private static final String BLOCK = "block";

    private final NestCommandSupport m_support;
    private final ExpeditionService m_expeditions;
    private final NestWorld m_world;

    MapCommands(NestCommandSupport _support, ExpeditionService _expeditions, NestWorld _world)
    {
        this.m_support = _support;
        this.m_expeditions = _expeditions;
        this.m_world = _world;
    }

    List<LiteralArgumentBuilder<CommandSourceStack>> build()
    {
        return List.of(
                Commands.literal("finish").then(m_support.nestArgument().executes(this::finish)),
                Commands.literal("unfinish").then(m_support.nestArgument().executes(this::unfinish)),
                Commands.literal("reset").then(m_support.nestArgument().executes(this::reset)),
                Commands.literal("setblock")
                        .then(Commands.argument("x", IntegerArgumentType.integer())
                                .then(Commands.argument("y", IntegerArgumentType.integer())
                                        .then(Commands.argument("z", IntegerArgumentType.integer())
                                                .then(Commands.argument(BLOCK, StringArgumentType.word())
                                                        .executes(this::setBlock))))));
    }

    private int finish(CommandContext<CommandSourceStack> _context)
    {
        return m_support.withNest(_context, (sender, nest) ->
        {
            if (m_expeditions.finish(nest.id()))
            {
                m_support.success(sender, NestCommandMessage.WON, nest.id());
            }
            else
            {
                m_support.error(sender, NestCommandMessage.NO_EXPEDITION, nest.id());
            }
        });
    }

    private int unfinish(CommandContext<CommandSourceStack> _context)
    {
        return m_support.withNest(_context, (sender, nest) ->
        {
            if (m_expeditions.unfinish(nest.id()))
            {
                m_support.success(sender, NestCommandMessage.SIDE_MISSION, nest.id());
            }
            else
            {
                m_support.error(sender, NestCommandMessage.NO_SIDE_MISSION, nest.id());
            }
        });
    }

    private int reset(CommandContext<CommandSourceStack> _context)
    {
        return m_support.withNest(_context, (sender, nest) ->
        {
            m_expeditions.reset(nest);
            m_support.success(sender, NestCommandMessage.RESET, nest.id());
        });
    }

    private int setBlock(CommandContext<CommandSourceStack> _context)
    {
        String name = StringArgumentType.getString(_context, BLOCK);
        Material block = Material.matchMaterial(name);
        if (block == null || !block.isBlock())
        {
            m_support.common().messages().error(_context.getSource().getSender(), NestCommandMessage.UNKNOWN_BLOCK,
                    Placeholder.unparsed(BLOCK, name));
            return 0;
        }
        m_world.place(Position.block(IntegerArgumentType.getInteger(_context, "x"),
                IntegerArgumentType.getInteger(_context, "y"), IntegerArgumentType.getInteger(_context, "z")), block);
        m_support.common().messages().success(_context.getSource().getSender(), NestCommandMessage.BLOCK_PLACED);
        return Command.SINGLE_SUCCESS;
    }
}
