package fr.byxis.fireland.world.ambience;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.world.WorldMessage;
import fr.byxis.fireland.world.WorldPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.entity.Player;

/**
 * The /ambientsound command: a player turns the ambient sounds on or off.
 */
public class AmbientSoundCommand implements CommandProvider
{
    private final CommandSupport m_support;
    private final SessionStore<Boolean> m_choices;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _choices whether each connected player wants to hear the sounds
     */
    public AmbientSoundCommand(CommandSupport _support, SessionStore<Boolean> _choices)
    {
        this.m_support = _support;
        this.m_choices = _choices;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("ambientsound")
                .requires(CommandSupport.requires(WorldPermission.AMBIENT_SOUNDS))
                .executes(this::run)
                .build();
    }

    @Override
    public String description()
    {
        return "Turn the ambient sounds on or off";
    }

    private int run(CommandContext<CommandSourceStack> _context)
    {
        m_support.runForPlayer(_context, this::toggle);
        return Command.SINGLE_SUCCESS;
    }

    /**
     * Change the choice of a player, and tell them.
     *
     * @param _player the player
     */
    void toggle(Player _player)
    {
        boolean isOn = m_choices.update(_player.getUniqueId(), current -> !current);
        m_support.messages().info(_player, isOn ? WorldMessage.AMBIENT_SOUNDS_ON : WorldMessage.AMBIENT_SOUNDS_OFF);
    }
}
