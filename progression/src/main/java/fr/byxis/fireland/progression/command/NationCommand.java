package fr.byxis.fireland.progression.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.progression.nation.NationDialog;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

/**
 * The /nation command.
 */
public class NationCommand implements CommandProvider
{
    private final CommandSupport m_support;
    private final NationDialog m_dialog;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _dialog  the choice of a nation
     */
    public NationCommand(CommandSupport _support, NationDialog _dialog)
    {
        this.m_support = _support;
        this.m_dialog = _dialog;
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
                .build();
    }

    @Override
    public String description()
    {
        return "Choose your nation";
    }
}
