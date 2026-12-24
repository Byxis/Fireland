package fr.byxis.fireland.hub.map;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.building.MapLock;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import org.bukkit.command.CommandSender;

/**
 * The /map command: a reviewer approves or refuses the zones, and opens the real map for a maintenance.
 */
public class MapCommand implements CommandProvider
{
    private static final String REASON = "reason";

    private final CommandSupport m_support;
    private final MapLock m_lock;
    private final MapZones m_zones;
    private final ZoneReview m_review;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _lock    opens and closes the map
     * @param _zones   every zone
     * @param _review  approves and refuses
     */
    public MapCommand(CommandSupport _support, MapLock _lock, MapZones _zones, ZoneReview _review)
    {
        this.m_support = _support;
        this.m_lock = _lock;
        this.m_zones = _zones;
        this.m_review = _review;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("map")
                .requires(CommandSupport.requires(HubPermission.MAP_PUBLISH))
                .then(action("open", m_lock::open))
                .then(action("close", m_lock::close))
                .then(Commands.literal("approve").then(ZoneCommand.argument(m_zones).executes(context ->
                        run(context, m_review::approve))))
                .then(Commands.literal("refuse").then(ZoneCommand.argument(m_zones)
                        .then(Commands.argument(REASON, StringArgumentType.greedyString()).executes(context ->
                                run(context, (sender, zone) -> m_review.refuse(sender, zone,
                                        StringArgumentType.getString(context, REASON)))))))
                .build();
    }

    @Override
    public String description()
    {
        return "Review the zones of the builders, open or close the real map";
    }

    private int run(CommandContext<CommandSourceStack> _context, BiConsumer<CommandSender, MapZone> _action)
    {
        ZoneCommand.find(_context, m_zones, m_support.messages())
                .ifPresent(zone -> _action.accept(_context.getSource().getSender(), zone));
        return Command.SINGLE_SUCCESS;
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
