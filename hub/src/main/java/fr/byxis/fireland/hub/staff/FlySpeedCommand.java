package fr.byxis.fireland.hub.staff;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import org.bukkit.entity.Player;

/**
 * The /speedfly command: the staff changes the speed of their flight.
 */
public class FlySpeedCommand implements CommandProvider
{
    private static final String SPEED = "speed";
    private static final float NORMAL = 1;
    private static final float MINIMUM = 0.1f;
    private static final float MAXIMUM = 10;
    private static final float GAME_SPEED = 0.1f;

    private final CommandSupport m_support;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     */
    public FlySpeedCommand(CommandSupport _support)
    {
        this.m_support = _support;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("speedfly")
                .requires(CommandSupport.requires(HubPermission.STAFF_FLY))
                .executes(context -> run(context, NORMAL))
                .then(Commands.argument(SPEED, FloatArgumentType.floatArg(MINIMUM, MAXIMUM))
                        .executes(context -> run(context, FloatArgumentType.getFloat(context, SPEED))))
                .build();
    }

    @Override
    public String description()
    {
        return "Change the speed of your flight, or give back the normal one";
    }

    @Override
    public List<String> aliases()
    {
        return List.of("fs", "sf", "flyspeed");
    }

    private int run(CommandContext<CommandSourceStack> _context, float _speed)
    {
        m_support.runForPlayer(_context, player -> change(player, _speed));
        return Command.SINGLE_SUCCESS;
    }

    private void change(Player _player, float _speed)
    {
        if (!_player.getAllowFlight())
        {
            m_support.messages().error(_player, HubMessage.FLY_NOT_ALLOWED);
            return;
        }
        _player.setFlying(true);
        _player.setFlySpeed(_speed * GAME_SPEED);
        m_support.messages().success(_player, HubMessage.FLY_CHANGED, Formatter.number(SPEED, _speed));
    }
}
