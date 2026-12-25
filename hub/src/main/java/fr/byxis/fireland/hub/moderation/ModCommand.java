package fr.byxis.fireland.hub.moderation;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.moderation.sheet.PlayerListMenu;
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
    private final Watches m_watches;
    private final PlayerListMenu m_list;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _mode    the staff mode
     * @param _watches the watched players
     * @param _list    the menus about the players
     */
    public ModCommand(CommandSupport _support, StaffMode _mode, Watches _watches, PlayerListMenu _list)
    {
        this.m_support = _support;
        this.m_mode = _mode;
        this.m_watches = _watches;
        this.m_list = _list;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("mod")
                .requires(CommandSupport.requires(HubPermission.STAFF_MODE))
                .executes(context -> run(context, this::enterOrOpenList))
                .then(Commands.literal("off").executes(context -> run(context, m_mode::leave)))
                .then(Commands.literal("see").then(CommandSupport.playerArgument().executes(this::see)))
                .then(CommandSupport.playerArgument().executes(this::watch))
                .build();
    }

    @Override
    public String description()
    {
        return "Watch the game without playing";
    }

    private void enterOrOpenList(Player _player)
    {
        if (m_mode.isInside(_player.getUniqueId()))
        {
            m_list.open(_player);
        }
        else
        {
            m_mode.enter(_player);
        }
    }

    private int see(CommandContext<CommandSourceStack> _context)
    {
        return run(_context, moderator ->
        {
            if (m_mode.isInside(moderator.getUniqueId()))
            {
                m_support.findKnown(_context).ifPresent(player -> m_list.openSheet(moderator, player));
            }
            else
            {
                m_support.messages().error(moderator, HubMessage.STAFF_MODE_OUTSIDE);
            }
        });
    }

    private int watch(CommandContext<CommandSourceStack> _context)
    {
        return run(_context, moderator ->
                m_support.findConnected(_context).ifPresent(player -> m_watches.start(moderator, player)));
    }

    private int run(CommandContext<CommandSourceStack> _context, Consumer<Player> _action)
    {
        m_support.runForPlayer(_context, _action);
        return Command.SINGLE_SUCCESS;
    }
}
