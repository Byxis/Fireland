package fr.byxis.fireland.notebook;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.notebook.book.NotebookOpener;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;

/**
 * The /notebook command. The links of the notebook use it to open a paper.
 */
public class NotebookCommand implements CommandProvider
{
    private static final String PAPER = "paper";

    private final CommandSupport m_support;
    private final NotebookOpener m_opener;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _opener  opens the notebook
     */
    public NotebookCommand(CommandSupport _support, NotebookOpener _opener)
    {
        this.m_support = _support;
        this.m_opener = _opener;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("notebook")
                .executes(context ->
                {
                    m_support.runForPlayer(context, m_opener::open);
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("read").then(Commands.argument(PAPER, StringArgumentType.word()).executes(context ->
                {
                    m_support.runForPlayer(context,
                            player -> m_opener.openPaper(player, StringArgumentType.getString(context, PAPER)));
                    return Command.SINGLE_SUCCESS;
                })))
                .build();
    }

    @Override
    public String description()
    {
        return "Open your notebook";
    }

    @Override
    public List<String> aliases()
    {
        return List.of("carnet");
    }
}
