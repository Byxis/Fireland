package fr.byxis.fireland.hub.sidebar;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.player.HubPlayer;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.entity.Player;

/**
 * The /sidebar command: a player hides or shows the sidebar.
 */
public class SidebarCommand implements CommandProvider
{
    private final CommandSupport m_support;
    private final SessionStore<HubPlayer> m_players;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _players the choices of the connected players
     */
    public SidebarCommand(CommandSupport _support, SessionStore<HubPlayer> _players)
    {
        this.m_support = _support;
        this.m_players = _players;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("sidebar")
                .requires(CommandSupport.requires(HubPermission.SIDEBAR_TOGGLE))
                .executes(context ->
                {
                    m_support.runForPlayer(context, this::toggle);
                    return Command.SINGLE_SUCCESS;
                })
                .build();
    }

    @Override
    public String description()
    {
        return "Hide or show the sidebar";
    }

    private void toggle(Player _player)
    {
        boolean isHidden = m_players.update(_player.getUniqueId(),
                player -> player.withSidebarHidden(!player.isSidebarHidden())).isSidebarHidden();
        m_players.saveNow(_player.getUniqueId());
        m_support.messages().success(_player, isHidden ? HubMessage.SIDEBAR_HIDDEN : HubMessage.SIDEBAR_SHOWN);
    }
}
