package fr.byxis.fireland.hub.restart;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.time.Duration;
import java.util.List;

/**
 * The /frestart command: the staff plans a restart of the server, or cancels it.
 */
public class RestartCommand implements CommandProvider
{
    private static final String MINUTES = "minutes";
    private static final int MAXIMUM_MINUTES = 1440;

    private final PlannedRestart m_restart;
    private final Messages m_messages;

    /**
     * Create the command.
     *
     * @param _restart  the planned restart
     * @param _messages the texts
     */
    public RestartCommand(PlannedRestart _restart, Messages _messages)
    {
        this.m_restart = _restart;
        this.m_messages = _messages;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("frestart")
                .requires(CommandSupport.requires(HubPermission.RESTART_MANAGE))
                .then(Commands.literal("stop").executes(this::cancel))
                .then(Commands.argument(MINUTES, IntegerArgumentType.integer(1, MAXIMUM_MINUTES)).executes(this::plan))
                .build();
    }

    @Override
    public String description()
    {
        return "Plan a restart of the server, or cancel it";
    }

    @Override
    public List<String> aliases()
    {
        return List.of("frs", "rs");
    }

    private int plan(CommandContext<CommandSourceStack> _context)
    {
        m_restart.plan(Duration.ofMinutes(IntegerArgumentType.getInteger(_context, MINUTES)));
        return Command.SINGLE_SUCCESS;
    }

    private int cancel(CommandContext<CommandSourceStack> _context)
    {
        if (!m_restart.cancel())
        {
            m_messages.error(_context.getSource().getSender(), HubMessage.RESTART_NOT_PLANNED);
        }
        return Command.SINGLE_SUCCESS;
    }
}
