package fr.byxis.fireland.analytics.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import fr.byxis.fireland.analytics.AnalyticsMessage;
import fr.byxis.fireland.analytics.map.ImageUpscaler;
import fr.byxis.fireland.analytics.map.MapArea;
import fr.byxis.fireland.analytics.map.MapImages;
import fr.byxis.fireland.analytics.map.MapLayer;
import fr.byxis.fireland.analytics.map.MapScanner;
import fr.byxis.fireland.core.message.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Optional;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.World;
import org.bukkit.command.CommandSender;

/**
 * The subcommands of /stats that make the maps: scan draws a world, and upscale enlarges a drawn map.
 */
public class MapCommands
{
    private static final int LARGE_IMAGE_SIDE = 5000;
    private static final String Y_MIN = "yMin";
    private static final String Y_MAX = "yMax";
    private static final String FILE = "file";
    private static final String MAXIMUM = "maximum";

    private final CommandSupport m_support;
    private final Messages m_messages;
    private final MapArguments m_arguments;
    private final MapScanner m_scanner;
    private final MapImages m_images;
    private final ImageUpscaler m_upscaler = new ImageUpscaler();

    /**
     * Create the subcommands.
     *
     * @param _support   the texts and the background work
     * @param _arguments reads the world, the layer and the settings
     * @param _scanner   draws the worlds
     * @param _images    the saved maps
     */
    public MapCommands(CommandSupport _support, MapArguments _arguments, MapScanner _scanner, MapImages _images)
    {
        this.m_support = _support;
        this.m_messages = _support.messages();
        this.m_arguments = _arguments;
        this.m_scanner = _scanner;
        this.m_images = _images;
    }

    LiteralArgumentBuilder<CommandSourceStack> scan()
    {
        RequiredArgumentBuilder<CommandSourceStack, Integer> highest =
                Commands.argument(Y_MAX, IntegerArgumentType.integer()).executes(context -> scan(context, 1));
        for (int zoom : MapArguments.ZOOMS)
        {
            highest.then(Commands.literal("x" + zoom).executes(context -> scan(context, zoom)));
        }
        return MapArguments.command("scan", MapArguments.layerArgument()
                .then(Commands.argument(Y_MIN, IntegerArgumentType.integer()).then(highest)));
    }

    LiteralArgumentBuilder<CommandSourceStack> upscale()
    {
        RequiredArgumentBuilder<CommandSourceStack, String> layer = MapArguments.layerArgument();
        for (int factor : MapArguments.ZOOMS)
        {
            layer.then(Commands.literal("x" + factor).executes(context -> upscale(context, factor)));
        }
        return MapArguments.command("upscale", layer);
    }

    private int scan(CommandContext<CommandSourceStack> _context, int _zoom)
    {
        CommandSender sender = _context.getSource().getSender();
        Optional<MapLayer> layer = m_arguments.readLayer(_context);
        if (layer.isEmpty())
        {
            return 0;
        }
        int yMin = IntegerArgumentType.getInteger(_context, Y_MIN);
        int yMax = IntegerArgumentType.getInteger(_context, Y_MAX);
        if (yMin > yMax)
        {
            m_messages.error(sender, AnalyticsMessage.SCAN_HEIGHTS);
            return 0;
        }
        Optional<MapArea> area = m_arguments.readArea(sender).map(settings -> settings.withZoom(_zoom));
        Optional<World> world = m_arguments.readWorld(_context);
        if (area.isEmpty() || world.isEmpty())
        {
            return 0;
        }
        return startScan(sender, world.get(), layer.get(), area.get(), yMin, yMax);
    }

    private int startScan(CommandSender _sender, World _world, MapLayer _layer, MapArea _area, int _yMin, int _yMax)
    {
        TagResolver size = TagResolver.resolver(
                Placeholder.unparsed("width", Integer.toString(_area.getWidth())),
                Placeholder.unparsed("height", Integer.toString(_area.getHeight())));
        int side = Math.max(_area.getWidth(), _area.getHeight());
        if (side > MapArea.MAX_IMAGE_SIDE)
        {
            m_messages.error(_sender, AnalyticsMessage.SCAN_TOO_LARGE, size, maximumSide());
            return 0;
        }
        ScanFeedback feedback = new ScanFeedback(_sender, m_messages, _layer.mapFileName());
        if (!m_scanner.start(_world, _layer, _area, _yMin, _yMax, feedback))
        {
            m_messages.error(_sender, AnalyticsMessage.SCAN_BUSY);
            return 0;
        }
        m_messages.success(_sender, AnalyticsMessage.SCAN_STARTED, size, Placeholder.unparsed(FILE, _layer.mapFileName()));
        if (side > LARGE_IMAGE_SIDE)
        {
            m_messages.info(_sender, AnalyticsMessage.SCAN_LARGE);
        }
        return Command.SINGLE_SUCCESS;
    }

    private int upscale(CommandContext<CommandSourceStack> _context, int _factor)
    {
        CommandSender sender = _context.getSource().getSender();
        Optional<MapLayer> layer = m_arguments.readLayer(_context);
        if (layer.isEmpty())
        {
            return 0;
        }
        String input = layer.get().mapFileName();
        String output = layer.get().upscaled(_factor).mapFileName();
        if (!m_images.exists(input))
        {
            m_messages.error(sender, AnalyticsMessage.MAP_MISSING, Placeholder.unparsed(FILE, input));
            return 0;
        }
        m_messages.info(sender, AnalyticsMessage.UPSCALE_STARTED);
        m_support.runInBackground(sender, () -> upscale(input, output, _factor), done ->
        {
            if (done)
            {
                m_messages.success(sender, AnalyticsMessage.UPSCALE_DONE, Placeholder.unparsed(FILE, output));
            }
            else
            {
                m_messages.error(sender, AnalyticsMessage.UPSCALE_TOO_LARGE, maximumSide());
            }
        });
        return Command.SINGLE_SUCCESS;
    }

    private boolean upscale(String _input, String _output, int _factor) throws IOException
    {
        Optional<BufferedImage> enlarged = m_upscaler.upscale(m_images.read(_input), _factor);
        if (enlarged.isEmpty())
        {
            return false;
        }
        m_images.write(_output, enlarged.get());
        return true;
    }

    private static TagResolver maximumSide()
    {
        return Placeholder.unparsed(MAXIMUM, Integer.toString(MapArea.MAX_IMAGE_SIDE));
    }
}
