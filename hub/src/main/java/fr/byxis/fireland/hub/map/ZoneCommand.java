package fr.byxis.fireland.hub.map;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BiConsumer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * The part /build zone of the command of the builders.
 */
public class ZoneCommand
{
    private static final String ZONE = "zone";

    private final CommandSupport m_support;
    private final MapZones m_zones;
    private final ZoneEditor m_editor;
    private final ZoneReview m_review;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _zones   every zone
     * @param _editor  changes the limits
     * @param _review  checks and submits
     */
    public ZoneCommand(CommandSupport _support, MapZones _zones, ZoneEditor _editor, ZoneReview _review)
    {
        this.m_support = _support;
        this.m_zones = _zones;
        this.m_editor = _editor;
        this.m_review = _review;
    }

    /**
     * Create the part of the command.
     *
     * @return the part, to add to /build
     */
    public LiteralArgumentBuilder<CommandSourceStack> build()
    {
        return Commands.literal(ZONE)
                .then(Commands.literal("create").then(Commands.argument(ZONE, StringArgumentType.word()).executes(context ->
                {
                    m_support.runForPlayer(context,
                            player -> m_editor.create(player, StringArgumentType.getString(context, ZONE)));
                    return Command.SINGLE_SUCCESS;
                })))
                .then(action("resize", m_editor::resize))
                .then(action("go", m_editor::go))
                .then(action("check", m_review::check))
                .then(Commands.literal("refresh").then(argument(m_zones).executes(context -> run(context, m_review::askRefresh))
                        .then(Commands.literal("confirm").executes(context -> run(context, m_review::refresh)))))
                .then(action("submit", m_review::submit))
                .then(action("delete", m_review::delete).requires(CommandSupport.requires(HubPermission.MAP_PUBLISH)));
    }

    private LiteralArgumentBuilder<CommandSourceStack> action(String _name, BiConsumer<Player, MapZone> _action)
    {
        return Commands.literal(_name).then(argument(m_zones).executes(context -> run(context, _action)));
    }

    private int run(CommandContext<CommandSourceStack> _context, BiConsumer<Player, MapZone> _action)
    {
        m_support.runForPlayer(_context, player ->
                find(_context, m_zones, m_support.messages()).ifPresent(zone -> _action.accept(player, zone)));
        return Command.SINGLE_SUCCESS;
    }

    /**
     * Create the argument that names a zone. It suggests the existing ones.
     *
     * @param _zones every zone
     * @return the argument
     */
    static RequiredArgumentBuilder<CommandSourceStack, String> argument(MapZones _zones)
    {
        return Commands.argument(ZONE, StringArgumentType.word()).suggests((context, builder) ->
        {
            _zones.all().stream().map(MapZone::name).filter(name -> name.startsWith(builder.getRemainingLowerCase()))
                    .forEach(builder::suggest);
            return builder.buildFuture();
        });
    }

    /**
     * Find the named zone, or tell the sender that it does not exist.
     *
     * @param _context  the typed command
     * @param _zones    every zone
     * @param _messages the texts
     * @return the zone
     */
    static Optional<MapZone> find(CommandContext<CommandSourceStack> _context, MapZones _zones, Messages _messages)
    {
        String name = StringArgumentType.getString(_context, ZONE).toLowerCase(Locale.ROOT);
        CommandSender sender = _context.getSource().getSender();
        Optional<MapZone> zone = _zones.find(name);
        if (zone.isEmpty())
        {
            _messages.error(sender, HubMessage.ZONE_UNKNOWN, MapZone.placeholder(name));
        }
        return zone;
    }
}
