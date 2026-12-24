package fr.byxis.fireland.world.heliport;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.world.WorldPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

/**
 * The /heliport command. The NPCs use it to open the menu for a player.
 */
public class HeliportCommand implements CommandProvider
{
    private final CommandSupport m_support;
    private final Consumer<Player> m_menu;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _menu    opens the menu of the heliport
     */
    public HeliportCommand(CommandSupport _support, Consumer<Player> _menu)
    {
        this.m_support = _support;
        this.m_menu = _menu;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("heliport")
                .requires(CommandSupport.requires(WorldPermission.HELIPORT_OPEN))
                .executes(this::openOwn)
                .then(Commands.literal("open").then(CommandSupport.playerArgument().executes(this::openFor)))
                .build();
    }

    @Override
    public String description()
    {
        return "Open the heliport";
    }

    @Override
    public List<String> aliases()
    {
        return List.of("menu");
    }

    private int openOwn(CommandContext<CommandSourceStack> _context)
    {
        m_support.runForPlayer(_context, m_menu);
        return Command.SINGLE_SUCCESS;
    }

    private int openFor(CommandContext<CommandSourceStack> _context)
    {
        m_support.findConnected(_context).ifPresent(m_menu);
        return Command.SINGLE_SUCCESS;
    }
}
