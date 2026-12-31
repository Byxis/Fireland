package fr.byxis.fireland.progression.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.progression.ProgressionMessage;
import fr.byxis.fireland.progression.ProgressionPermission;
import fr.byxis.fireland.progression.nation.NationDialog;
import fr.byxis.fireland.progression.nation.Nations;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * The /nation command.
 */
public class NationCommand implements CommandProvider
{
    private final CommandSupport m_support;
    private final NationDialog m_dialog;
    private final Nations m_nations;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _dialog  the choice of a nation
     * @param _nations the nations
     */
    public NationCommand(CommandSupport _support, NationDialog _dialog, Nations _nations)
    {
        this.m_support = _support;
        this.m_dialog = _dialog;
        this.m_nations = _nations;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("nation")
                .executes(context ->
                {
                    m_support.runForPlayer(context, m_dialog::open);
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("allow")
                        .requires(CommandSupport.requires(ProgressionPermission.NATION_MANAGE))
                        .then(CommandSupport.playerArgument().executes(this::allow)))
                .build();
    }

    @Override
    public String description()
    {
        return "Choose your nation, or offer a change to a player";
    }

    private int allow(CommandContext<CommandSourceStack> _context)
    {
        m_support.findConnected(_context).ifPresent(player -> offer(_context.getSource().getSender(), player));
        return Command.SINGLE_SUCCESS;
    }

    private void offer(CommandSender _sender, Player _player)
    {
        if (m_nations.allowChoice(_player))
        {
            m_support.messages().success(_sender, ProgressionMessage.NATION_ALLOWED,
                    Placeholder.unparsed("player", _player.getName()));
            m_support.messages().success(_player, ProgressionMessage.NATION_OFFERED);
        }
        else
        {
            m_support.messages().error(_sender, ProgressionMessage.NATION_ALREADY_ALLOWED,
                    Placeholder.unparsed("player", _player.getName()));
        }
    }
}
