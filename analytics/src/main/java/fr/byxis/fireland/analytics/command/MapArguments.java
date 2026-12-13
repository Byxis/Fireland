package fr.byxis.fireland.analytics.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import fr.byxis.fireland.analytics.AnalyticsMessage;
import fr.byxis.fireland.analytics.map.MapArea;
import fr.byxis.fireland.analytics.map.MapLayer;
import fr.byxis.fireland.core.message.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;

/**
 * Read the arguments shared by every subcommand that works on a map, and tell the sender when one is wrong.
 */
public class MapArguments
{
    /** The zooms that a map can have, as they are typed. */
    static final List<Integer> ZOOMS = List.of(2, 4);

    private static final String WORLD = "world";
    private static final String LAYER = "layer";
    private static final List<String> USUAL_LAYERS = List.of("surface", "surface_x2", "surface_x4");

    private final Messages m_messages;
    private final Supplier<MapArea> m_settings;

    /**
     * Create the reader.
     *
     * @param _support  the texts
     * @param _settings reads the area of the maps, or throws an IllegalArgumentException if its settings are wrong
     */
    public MapArguments(CommandSupport _support, Supplier<MapArea> _settings)
    {
        this.m_messages = _support.messages();
        this.m_settings = _settings;
    }

    /**
     * Build a subcommand that starts with a world and a layer.
     *
     * @param _name  the name of the subcommand
     * @param _layer the argument made by {@link #layerArgument()}, with what comes after it
     * @return the subcommand
     */
    static LiteralArgumentBuilder<CommandSourceStack> command(
            String _name, RequiredArgumentBuilder<CommandSourceStack, String> _layer)
    {
        return Commands.literal(_name)
                .then(Commands.argument(WORLD, StringArgumentType.word())
                        .suggests(CommandSupport.suggest(() -> Bukkit.getWorlds().stream().map(World::getName).toList()))
                        .then(_layer));
    }

    static RequiredArgumentBuilder<CommandSourceStack, String> layerArgument()
    {
        return Commands.argument(LAYER, StringArgumentType.word()).suggests(CommandSupport.suggest(USUAL_LAYERS));
    }

    Optional<World> readWorld(CommandContext<CommandSourceStack> _context)
    {
        String name = StringArgumentType.getString(_context, WORLD);
        Optional<World> world = Optional.ofNullable(Bukkit.getWorld(name));
        if (world.isEmpty())
        {
            m_messages.error(sender(_context), AnalyticsMessage.UNKNOWN_WORLD, Placeholder.unparsed(WORLD, name));
        }
        return world;
    }

    Optional<MapLayer> readLayer(CommandContext<CommandSourceStack> _context)
    {
        Optional<World> world = readWorld(_context);
        if (world.isEmpty())
        {
            return Optional.empty();
        }
        String name = StringArgumentType.getString(_context, LAYER);
        if (!MapLayer.isValidName(name))
        {
            m_messages.error(sender(_context), AnalyticsMessage.UNKNOWN_LAYER, Placeholder.unparsed(LAYER, name));
            return Optional.empty();
        }
        return Optional.of(new MapLayer(world.get().getName(), name));
    }

    Optional<MapArea> readArea(CommandSender _sender)
    {
        try
        {
            return Optional.of(m_settings.get());
        }
        catch (IllegalArgumentException e)
        {
            m_messages.error(_sender, AnalyticsMessage.MAP_SETTINGS_INVALID, Placeholder.unparsed("reason", e.getMessage()));
            return Optional.empty();
        }
    }

    private static CommandSender sender(CommandContext<CommandSourceStack> _context)
    {
        return _context.getSource().getSender();
    }
}
