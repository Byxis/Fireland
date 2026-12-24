package fr.byxis.fireland.world.respawn;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.world.WorldMessage;
import fr.byxis.fireland.world.WorldPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * The /safezone command. The end of the tutorial uses it to send a new player to a safe zone drawn at random.
 */
public class SafeZoneCommand implements CommandProvider
{
    private final CommandSupport m_support;
    private final RespawnPoints m_points;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _points  draws the safe zone
     */
    public SafeZoneCommand(CommandSupport _support, RespawnPoints _points)
    {
        this.m_support = _support;
        this.m_points = _points;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("safezone")
                .requires(CommandSupport.requires(WorldPermission.SAFE_ZONE_SEND))
                .then(Commands.literal("send").then(CommandSupport.playerArgument().executes(this::send)))
                .build();
    }

    @Override
    public String description()
    {
        return "Send a player to a safe zone drawn at random";
    }

    private int send(CommandContext<CommandSourceStack> _context)
    {
        m_support.findConnected(_context).ifPresent(player -> send(_context.getSource().getSender(), player));
        return Command.SINGLE_SUCCESS;
    }

    /**
     * Send a player to a safe zone, and tell who asked for it.
     *
     * @param _sender who typed the command
     * @param _player who leaves
     */
    void send(CommandSender _sender, Player _player)
    {
        TagResolver name = Placeholder.unparsed("player", _player.getName());
        if (_player.teleport(m_points.draw(_player)))
        {
            m_support.messages().success(_sender, WorldMessage.SAFE_ZONE_SENT, name);
        }
        else
        {
            m_support.messages().error(_sender, WorldMessage.SAFE_ZONE_NOT_SENT, name);
        }
    }
}
