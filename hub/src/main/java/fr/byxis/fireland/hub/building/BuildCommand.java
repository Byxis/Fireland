package fr.byxis.fireland.hub.building;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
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
 * The /build command: a builder goes to the world of the builders, works on the zones and the notes, then comes back to the
 * game.
 */
public class BuildCommand implements CommandProvider
{
    private static final String TEXT = "text";

    private final CommandSupport m_support;
    private final BuildMode m_mode;
    private final BuildNotes m_notes;
    private final Consumer<Player> m_zoneList;
    private final ArgumentBuilder<CommandSourceStack, ?> m_zones;

    /**
     * Create the command.
     *
     * @param _support  what the commands share
     * @param _mode     the build mode
     * @param _notes    the notes of the builders
     * @param _zoneList shows the zones to a builder who is already in the mode
     * @param _zones    the part /build zone
     */
    public BuildCommand(CommandSupport _support, BuildMode _mode, BuildNotes _notes, Consumer<Player> _zoneList,
                        ArgumentBuilder<CommandSourceStack, ?> _zones)
    {
        this.m_support = _support;
        this.m_mode = _mode;
        this.m_notes = _notes;
        this.m_zoneList = _zoneList;
        this.m_zones = _zones;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("build")
                .requires(CommandSupport.requires(HubPermission.BUILD_USE))
                .executes(context -> run(context, this::enterOrList))
                .then(Commands.literal("off").executes(context -> run(context, m_mode::leave)))
                .then(m_zones)
                .then(Commands.literal("note")
                        .then(Commands.literal("remove").executes(context -> run(context, m_notes::removeNearest)))
                        .then(Commands.argument(TEXT, StringArgumentType.greedyString()).executes(context -> run(context,
                                player -> m_notes.add(player, StringArgumentType.getString(context, TEXT))))))
                .build();
    }

    @Override
    public String description()
    {
        return "Build in a copy of the map";
    }

    private void enterOrList(Player _player)
    {
        if (m_mode.isInside(_player))
        {
            m_zoneList.accept(_player);
        }
        else
        {
            m_mode.enter(_player);
        }
    }

    private int run(CommandContext<CommandSourceStack> _context, Consumer<Player> _action)
    {
        m_support.runForPlayer(_context, _action);
        return Command.SINGLE_SUCCESS;
    }
}
