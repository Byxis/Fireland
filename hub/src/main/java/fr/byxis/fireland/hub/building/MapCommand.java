package fr.byxis.fireland.hub.building;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.hub.HubPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.function.Consumer;
import org.bukkit.command.CommandSender;

/**
 * The /map command: a reviewer opens the real map for a maintenance, then closes it.
 */
public class MapCommand implements CommandProvider
{
    private final MapLock m_lock;

    /**
     * Create the command.
     *
     * @param _lock opens and closes the map
     */
    public MapCommand(MapLock _lock)
    {
        this.m_lock = _lock;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("map")
                .requires(CommandSupport.requires(HubPermission.MAP_PUBLISH))
                .then(action("open", m_lock::open))
                .then(action("close", m_lock::close))
                .build();
    }

    @Override
    public String description()
    {
        return "Open or close the real map to the builders";
    }

    private static LiteralArgumentBuilder<CommandSourceStack> action(String _name, Consumer<CommandSender> _action)
    {
        return Commands.literal(_name).executes(context ->
        {
            _action.accept(context.getSource().getSender());
            return Command.SINGLE_SUCCESS;
        });
    }
}
