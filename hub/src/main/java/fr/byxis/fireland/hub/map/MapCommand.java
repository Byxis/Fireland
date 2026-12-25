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
 * The /map command: a reviewer approves or refuses the zones, prepares the updates, and opens the real
 * map for a maintenance.
 */
public class MapCommand implements CommandProvider
{
    private static final String REASON = "reason";
    private static final String UPDATE = "update";
    private static final String FILE = "file";

    private final CommandSupport m_support;
    private final MapLock m_lock;
    private final MapZones m_zones;
    private final ZoneReview m_review;
    private final MapUpdates m_updates;
    private final MapImport m_import;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _lock    opens and closes the map
     * @param _zones   every zone
     * @param _review  approves and refuses
     * @param _updates prepares the updates
     * @param _import  brings the builds made outside the game
     */
    public MapCommand(CommandSupport _support, MapLock _lock, MapZones _zones, ZoneReview _review, MapUpdates _updates,
                      MapImport _import)
    {
        this.m_support = _support;
        this.m_lock = _lock;
        this.m_zones = _zones;
        this.m_review = _review;
        this.m_updates = _updates;
        this.m_import = _import;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("map")
                .requires(CommandSupport.requires(HubPermission.MAP_PUBLISH))
                .then(action("open", m_lock::open))
                .then(action("close", m_lock::close))
                .then(action("cancel", sender -> m_updates.cancel(sender)))
                .then(action("undo", sender -> m_updates.undo(sender)))
                .then(Commands.literal("publish").then(Commands.argument(UPDATE, StringArgumentType.word()).executes(context ->
                {
                    m_updates.publish(context.getSource().getSender(), StringArgumentType.getString(context, UPDATE));
                    return Command.SINGLE_SUCCESS;
                })))
                .then(Commands.literal("import").then(Commands.argument(FILE, StringArgumentType.word())
                        .suggests((context, builder) ->
                        {
                            m_import.names().stream().filter(name -> name.startsWith(builder.getRemainingLowerCase()))
                                    .forEach(builder::suggest);
                            return builder.buildFuture();
                        }).executes(context ->
                        {
                            m_import.run(context.getSource().getSender(), StringArgumentType.getString(context, FILE));
                            return Command.SINGLE_SUCCESS;
                        })))
                .then(Commands.literal("approve").then(ZoneCommand.argument(m_zones)
                        .executes(context -> run(context, (sender, zone) -> m_review.approve(sender, zone, false)))
                        .then(Commands.literal("confirm").executes(context ->
                                run(context, (sender, zone) -> m_review.approve(sender, zone, true))))))
                .then(Commands.literal("refuse").then(ZoneCommand.argument(m_zones)
                        .then(Commands.argument(REASON, StringArgumentType.greedyString()).executes(context ->
                                run(context, (sender, zone) -> m_review.refuse(sender, zone,
                                        StringArgumentType.getString(context, REASON)))))))
                .build();
    }

    @Override
    public String description()
    {
        return "Review the zones of the builders, update the real map, open or close it";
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
