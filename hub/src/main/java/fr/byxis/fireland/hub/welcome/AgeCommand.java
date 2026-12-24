package fr.byxis.fireland.hub.welcome;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.persistence.RepositoryException;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.player.HubPlayers;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;

/**
 * The /age command: the staff unblocks a player who said that they were too young. The question is asked again.
 */
public class AgeCommand implements CommandProvider
{
    private final CommandSupport m_support;
    private final HubPlayers m_players;
    private final Executor m_background;
    private final Logger m_logger;

    /**
     * Create the command.
     *
     * @param _support    what the commands share
     * @param _players    the answers of the players
     * @param _background runs what uses the database, off the main thread
     * @param _logger     the logger that reports a failure
     */
    public AgeCommand(CommandSupport _support, HubPlayers _players, Executor _background, Logger _logger)
    {
        this.m_support = _support;
        this.m_players = _players;
        this.m_background = _background;
        this.m_logger = _logger;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("age")
                .requires(CommandSupport.requires(HubPermission.AGE_MANAGE))
                .then(Commands.literal("unblock").then(CommandSupport.playerArgument().executes(this::run)))
                .build();
    }

    @Override
    public String description()
    {
        return "Unblock a player who said that they were too young";
    }

    private int run(CommandContext<CommandSourceStack> _context)
    {
        CommandSender sender = _context.getSource().getSender();
        m_support.findKnown(_context).ifPresent(player -> m_background.execute(() -> unblock(sender, player)));
        return Command.SINGLE_SUCCESS;
    }

    private void unblock(CommandSender _sender, KnownPlayer _player)
    {
        try
        {
            boolean isBlocked = m_players.read(_player.uuid()).isBlocked();
            if (isBlocked)
            {
                m_players.change(_player.uuid(), player -> player.withAge(null));
            }
            m_support.messages().info(_sender, isBlocked ? HubMessage.AGE_UNBLOCKED : HubMessage.AGE_NOT_BLOCKED,
                    Placeholder.unparsed("player", _player.name()));
        }
        catch (RepositoryException e)
        {
            m_logger.log(Level.SEVERE, "Could not unblock " + _player.name(), e);
            m_support.messages().error(_sender, HubMessage.AGE_UNAVAILABLE);
        }
    }
}
