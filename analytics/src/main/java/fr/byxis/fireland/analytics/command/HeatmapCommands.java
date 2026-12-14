package fr.byxis.fireland.analytics.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import fr.byxis.fireland.analytics.AnalyticsMessage;
import fr.byxis.fireland.analytics.fact.FactPosition;
import fr.byxis.fireland.analytics.fact.FactRepository;
import fr.byxis.fireland.analytics.map.ChestSampler;
import fr.byxis.fireland.analytics.map.HeatmapRenderer;
import fr.byxis.fireland.analytics.map.MapArea;
import fr.byxis.fireland.analytics.map.MapImages;
import fr.byxis.fireland.analytics.map.MapLayer;
import fr.byxis.fireland.core.message.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * The subcommands of /stats that draw a heatmap over a scanned map: heatmap shows the recorded facts, and test shows
 * invented openings that are never saved.
 */
public class HeatmapCommands
{
    private static final String EVERY_TYPE = "ALL";
    private static final String TYPE = "type";
    private static final String DAYS = "days";
    private static final String RADIUS = "radius";
    private static final String COUNT = "count";
    private static final int DEFAULT_RADIUS = 200;
    private static final int MAXIMUM_RADIUS = 1000;
    private static final int DEFAULT_COUNT = 100;
    private static final int MAXIMUM_COUNT = 10_000;

    private final CommandSupport m_support;
    private final Messages m_messages;
    private final MapArguments m_arguments;
    private final FactRepository m_repository;
    private final MapImages m_images;
    private final Clock m_clock;
    private final HeatmapRenderer m_renderer = new HeatmapRenderer();
    private final ChestSampler m_sampler = new ChestSampler();

    /**
     * Create the subcommands.
     *
     * @param _support    the texts and the background work
     * @param _arguments  reads the world, the layer and the settings
     * @param _repository the stored facts
     * @param _images     the saved maps
     * @param _clock      gives the current date
     */
    public HeatmapCommands(CommandSupport _support, MapArguments _arguments, FactRepository _repository,
            MapImages _images, Clock _clock)
    {
        this.m_support = _support;
        this.m_messages = _support.messages();
        this.m_arguments = _arguments;
        this.m_repository = _repository;
        this.m_images = _images;
        this.m_clock = _clock;
    }

    LiteralArgumentBuilder<CommandSourceStack> heatmap()
    {
        List<String> filters = Stream.concat(Stream.of(EVERY_TYPE), m_support.types().stream()).toList();
        return MapArguments.command("heatmap", MapArguments.layerArgument()
                .then(Commands.argument(TYPE, StringArgumentType.word())
                        .suggests(CommandSupport.suggest(filters))
                        .executes(context -> drawFacts(context, CommandSupport.ALWAYS))
                        .then(Commands.argument(DAYS, IntegerArgumentType.integer(1))
                                .executes(context -> drawFacts(context, IntegerArgumentType.getInteger(context, DAYS))))));
    }

    LiteralArgumentBuilder<CommandSourceStack> test()
    {
        return MapArguments.command("test", MapArguments.layerArgument()
                .executes(context -> drawTest(context, DEFAULT_RADIUS, DEFAULT_COUNT))
                .then(Commands.argument(RADIUS, IntegerArgumentType.integer(1, MAXIMUM_RADIUS))
                        .executes(context -> drawTest(context,
                                IntegerArgumentType.getInteger(context, RADIUS), DEFAULT_COUNT))
                        .then(Commands.argument(COUNT, IntegerArgumentType.integer(1, MAXIMUM_COUNT))
                                .executes(context -> drawTest(context,
                                        IntegerArgumentType.getInteger(context, RADIUS),
                                        IntegerArgumentType.getInteger(context, COUNT))))));
    }

    private int drawFacts(CommandContext<CommandSourceStack> _context, int _days)
    {
        CommandSender sender = _context.getSource().getSender();
        Optional<MapLayer> layer = m_arguments.readLayer(_context);
        if (layer.isEmpty())
        {
            return 0;
        }
        String filter = StringArgumentType.getString(_context, TYPE);
        Optional<String> type = Optional.empty();
        if (!EVERY_TYPE.equalsIgnoreCase(filter))
        {
            type = m_support.findType(sender, filter);
            if (type.isEmpty())
            {
                return 0;
            }
        }
        Optional<String> wanted = type;
        return draw(sender, layer.get(), filter.toLowerCase(Locale.ROOT), () -> m_repository.findPositions(
                layer.get().world(), wanted, CommandSupport.since(m_clock, _days)));
    }

    private int drawTest(CommandContext<CommandSourceStack> _context, int _radius, int _count)
    {
        CommandSender sender = _context.getSource().getSender();
        Optional<MapLayer> layer = m_arguments.readLayer(_context);
        if (layer.isEmpty())
        {
            return 0;
        }
        if (!(sender instanceof Player player) || !player.getWorld().getName().equals(layer.get().world()))
        {
            m_messages.error(sender, AnalyticsMessage.TEST_PLAYERS_ONLY, Placeholder.unparsed("world", layer.get().world()));
            return 0;
        }
        List<FactPosition> chests = m_sampler.findChests(player.getLocation(), _radius);
        if (chests.isEmpty())
        {
            m_messages.error(sender, AnalyticsMessage.TEST_NO_CHEST, number(RADIUS, _radius));
            return 0;
        }
        m_messages.info(sender, AnalyticsMessage.TEST_FOUND,
                number("chests", chests.size()), number(RADIUS, _radius), number(COUNT, _count));
        List<FactPosition> openings = m_sampler.inventOpenings(chests, _count);
        return draw(sender, layer.get(), "test", () -> openings);
    }

    private int draw(CommandSender _sender, MapLayer _layer, String _suffix, Supplier<List<FactPosition>> _positions)
    {
        TagResolver map = Placeholder.unparsed("file", _layer.mapFileName());
        if (!m_images.exists(_layer.mapFileName()))
        {
            m_messages.error(_sender, AnalyticsMessage.MAP_MISSING, map);
            return 0;
        }
        Optional<MapArea> area = m_arguments.readArea(_sender);
        if (area.isEmpty())
        {
            return 0;
        }
        String output = _layer.heatmapFileName(_suffix);
        m_messages.info(_sender, AnalyticsMessage.HEATMAP_STARTED);
        m_support.runInBackground(_sender, () -> render(_layer, output, area.get(), _positions), points ->
        {
            if (points.isPresent())
            {
                m_messages.success(_sender, AnalyticsMessage.HEATMAP_DONE,
                        number(COUNT, points.getAsInt()), Placeholder.unparsed("file", output));
            }
            else
            {
                m_messages.error(_sender, AnalyticsMessage.MAP_OUTDATED, map);
            }
        });
        return Command.SINGLE_SUCCESS;
    }

    private OptionalInt render(MapLayer _layer, String _output, MapArea _area, Supplier<List<FactPosition>> _positions)
            throws IOException
    {
        BufferedImage map = m_images.read(_layer.mapFileName());
        Optional<MapArea> area = _area.matchImage(map.getWidth(), map.getHeight());
        if (area.isEmpty())
        {
            return OptionalInt.empty();
        }
        List<FactPosition> positions = _positions.get();
        m_renderer.draw(map, positions, area.get());
        m_images.write(_output, map);
        return OptionalInt.of(positions.size());
    }

    private static TagResolver number(String _name, int _value)
    {
        return Placeholder.unparsed(_name, Integer.toString(_value));
    }
}
