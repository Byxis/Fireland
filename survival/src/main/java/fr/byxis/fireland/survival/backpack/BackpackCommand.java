package fr.byxis.fireland.survival.backpack;

import static fr.byxis.fireland.common.message.Placeholders.number;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.fireland.survival.SurvivalPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;

/**
 * The /backpack command: the staff looks into the backpacks of a connected player.
 */
class BackpackCommand implements CommandProvider
{
    private static final String POSITION = "position";

    private final CommandSupport m_support;
    private final Backpacks m_backpacks;

    BackpackCommand(CommandSupport _support, Backpacks _backpacks)
    {
        this.m_support = _support;
        this.m_backpacks = _backpacks;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("backpack")
                .requires(CommandSupport.requires(SurvivalPermission.BACKPACK_SEE))
                .then(CommandSupport.playerArgument()
                        .executes(context -> run(context, 1))
                        .then(Commands.argument(POSITION, IntegerArgumentType.integer(1))
                                .executes(context -> run(context, IntegerArgumentType.getInteger(context, POSITION)))))
                .build();
    }

    @Override
    public String description()
    {
        return "Look into the backpacks of a player";
    }

    private int run(CommandContext<CommandSourceStack> _context, int _position)
    {
        m_support.runForPlayer(_context, viewer ->
                m_support.findConnected(_context).ifPresent(owner -> inspect(viewer, owner, _position)));
        return Command.SINGLE_SUCCESS;
    }

    private void inspect(Player _viewer, Player _owner, int _position)
    {
        List<Integer> slots = m_backpacks.findCarried(_owner);
        m_support.messages().info(_viewer, SurvivalMessage.BACKPACK_COUNT, Placeholder.unparsed("player", _owner.getName()),
                number("count", slots.size()));
        if (_position <= slots.size()
                && !m_backpacks.inspect(_viewer, _owner.getInventory().getItem(slots.get(_position - 1))))
        {
            m_support.messages().info(_viewer, SurvivalMessage.BACKPACK_NEVER_OPENED);
        }
    }
}
