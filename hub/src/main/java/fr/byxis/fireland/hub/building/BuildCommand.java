package fr.byxis.fireland.hub.building;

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
 * The /build command: a builder goes to the world of the builders, then comes back to the game.
 */
public class BuildCommand implements CommandProvider
{
    private final CommandSupport m_support;
    private final BuildMode m_mode;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _mode    the build mode
     */
    public BuildCommand(CommandSupport _support, BuildMode _mode)
    {
        this.m_support = _support;
        this.m_mode = _mode;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("build")
                .requires(CommandSupport.requires(HubPermission.BUILD_USE))
                .executes(context -> run(context, m_mode::enter))
                .then(Commands.literal("off").executes(context -> run(context, m_mode::leave)))
                .build();
    }

    @Override
    public String description()
    {
        return "Build in a copy of the map";
    }

    private int run(CommandContext<CommandSourceStack> _context, Consumer<Player> _action)
    {
        m_support.runForPlayer(_context, _action);
        return Command.SINGLE_SUCCESS;
    }
}
