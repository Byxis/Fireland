package fr.byxis.fireland.faction.zone;

import static fr.byxis.fireland.common.message.Placeholders.number;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.common.place.BlockPlace;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.FactionPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Arrays;
import java.util.Collection;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;

/**
 * The /zone command, with which the staff places the zones and changes their values.
 */
class ZoneCommand implements CommandProvider
{
    private static final String ZONE = "zone";
    private static final String RADIUS = "radius";
    private static final String VALUE = "value";
    private static final String NUMBER = "number";

    private final CommandSupport m_support;
    private final Messages m_messages;
    private final ZoneFile m_file;
    private final Zones m_zones;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _file    the zones
     * @param _zones   who holds them
     */
    ZoneCommand(CommandSupport _support, ZoneFile _file, Zones _zones)
    {
        this.m_support = _support;
        this.m_messages = _support.messages();
        this.m_file = _file;
        this.m_zones = _zones;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal(ZONE)
                .requires(CommandSupport.requires(FactionPermission.ZONE))
                .then(Commands.literal("create").then(Commands.argument(ZONE, StringArgumentType.word())
                        .then(Commands.argument(RADIUS, IntegerArgumentType.integer(ZoneValue.RADIUS.minimum(),
                                ZoneValue.MAXIMUM)).executes(this::create))))
                .then(Commands.literal("delete").then(zoneArgument().executes(this::delete)))
                .then(Commands.literal("set").then(zoneArgument()
                        .then(Commands.literal("teleport").executes(this::changeArrival))
                        .then(word(VALUE, () -> Arrays.stream(ZoneValue.values()).map(ZoneValue::id).toList())
                                .then(Commands.argument(NUMBER, IntegerArgumentType.integer(0, ZoneValue.MAXIMUM))
                                        .executes(this::changeValue)))))
                .build();
    }

    @Override
    public String description()
    {
        return "Place the capture zones and change their values";
    }

    private int create(CommandContext<CommandSourceStack> _context)
    {
        m_support.runForPlayer(_context, player ->
        {
            String id = StringArgumentType.getString(_context, ZONE);
            if (!ZoneFile.isValidId(id))
            {
                m_messages.error(player, ZoneMessage.STAFF_NAME_INVALID);
            }
            else if (m_file.find(id).isPresent())
            {
                m_messages.error(player, ZoneMessage.STAFF_EXISTS, Placeholder.unparsed(ZONE, id));
            }
            else
            {
                m_file.create(id, BlockPlace.of(player.getLocation()), IntegerArgumentType.getInteger(_context, RADIUS));
                m_messages.success(player, ZoneMessage.STAFF_CREATED, Placeholder.unparsed(ZONE, id));
            }
        });
        return Command.SINGLE_SUCCESS;
    }

    private int delete(CommandContext<CommandSourceStack> _context)
    {
        return change(_context, zone ->
        {
            m_file.remove(zone.id());
            m_zones.forget(zone.id());
            m_messages.success(_context.getSource().getSender(), ZoneMessage.STAFF_DELETED, ZoneMessage.zone(zone));
        });
    }

    private int changeArrival(CommandContext<CommandSourceStack> _context)
    {
        m_support.runForPlayer(_context, player -> change(_context, zone ->
        {
            m_file.put(zone.withArrival(BlockPlace.of(player.getLocation())));
            m_messages.success(player, ZoneMessage.STAFF_ARRIVAL, ZoneMessage.zone(zone));
        }));
        return Command.SINGLE_SUCCESS;
    }

    private int changeValue(CommandContext<CommandSourceStack> _context)
    {
        CommandSender sender = _context.getSource().getSender();
        String name = StringArgumentType.getString(_context, VALUE);
        int number = IntegerArgumentType.getInteger(_context, NUMBER);
        Optional<ZoneValue> value = ZoneValue.find(name);
        if (value.isEmpty())
        {
            m_messages.error(sender, ZoneMessage.STAFF_UNKNOWN_VALUE, Placeholder.unparsed(VALUE, name));
            return Command.SINGLE_SUCCESS;
        }
        if (number < value.get().minimum())
        {
            m_messages.error(sender, ZoneMessage.STAFF_TOO_SMALL, Placeholder.unparsed(VALUE, name),
                    number("minimum", value.get().minimum()));
            return Command.SINGLE_SUCCESS;
        }
        return change(_context, zone ->
        {
            m_file.put(zone.with(value.get(), number));
            m_messages.success(sender, ZoneMessage.STAFF_CHANGED, ZoneMessage.zone(zone),
                    Placeholder.unparsed(VALUE, name), number(NUMBER, number));
        });
    }

    private int change(CommandContext<CommandSourceStack> _context, Consumer<Zone> _change)
    {
        String id = StringArgumentType.getString(_context, ZONE);
        m_file.find(id).ifPresentOrElse(_change, () -> m_messages.error(_context.getSource().getSender(),
                ZoneMessage.STAFF_UNKNOWN, Placeholder.unparsed(ZONE, id)));
        return Command.SINGLE_SUCCESS;
    }

    private RequiredArgumentBuilder<CommandSourceStack, String> zoneArgument()
    {
        return word(ZONE, () -> m_file.all().stream().map(Zone::id).toList());
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> word(String _name,
            Supplier<Collection<String>> _suggested)
    {
        return Commands.argument(_name, StringArgumentType.word()).suggests((context, builder) ->
        {
            _suggested.get().stream().filter(text -> text.startsWith(builder.getRemainingLowerCase()))
                    .forEach(builder::suggest);
            return builder.buildFuture();
        });
    }
}
