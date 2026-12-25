package fr.byxis.fireland.hub.moderation;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.hub.HubPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

/**
 * The /mod command: a moderator watches the game, then comes back to it.
 */
public class ModCommand implements CommandProvider
{
    private final CommandSupport m_support;
    private final StaffMode m_mode;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _mode    the staff mode
     */
    public ModCommand(CommandSupport _support, StaffMode _mode)
    {
        this.m_support = _support;
        this.m_mode = _mode;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("mod")
                .requires(CommandSupport.requires(HubPermission.STAFF_MODE))
                .executes(context -> run(context, m_mode::enter))
                .then(Commands.literal("off").executes(context -> run(context, m_mode::leave)))
                .build();
    }

    @Override
    public String description()
    {
        return "Watch the game without playing";
    }

    private int run(CommandContext<CommandSourceStack> _context, Consumer<Player> _action)
    {
        m_support.runForPlayer(_context, _action);
        return Command.SINGLE_SUCCESS;
    }
}
