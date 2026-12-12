package fr.byxis.analytics.command;

import fr.byxis.analytics.AnalyticsManager;
import fr.byxis.analytics.AnalyticsRepository;
import fr.byxis.analytics.DataCollector;
import fr.byxis.analytics.LogType;
import fr.byxis.fireland.Fireland;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;

/**
 * Handle the /stats command, used by the admins to read the analytics.
 *
 * <ul>
 *     <li>/stats flush: save the buffered events in the database now.</li>
 *     <li>/stats count [days]: number of events per type.</li>
 *     <li>/stats scan &lt;world&gt; &lt;layer&gt; &lt;yMin&gt; &lt;yMax&gt; [x2|x4]: render the world into
 *     map_&lt;world&gt;_&lt;layer&gt;.png, with more detail when a zoom is given.</li>
 *     <li>/stats upscale &lt;world&gt; &lt;layer&gt; &lt;x2|x4&gt;: enlarge the map into the layer
 *     &lt;layer&gt;_x2 or &lt;layer&gt;_x4.</li>
 *     <li>/stats heatmap &lt;world&gt; &lt;layer&gt; &lt;ALL|LOOT|KILL|DEATH|type&gt; [days]: draw the events
 *     over map_&lt;world&gt;_&lt;layer&gt;.png.</li>
 *     <li>/stats test &lt;world&gt; &lt;layer&gt; [radius] [count]: draw invented openings of the chests around the player,
 *     without saving them.</li>
 * </ul>
 */
public class StatsCommand implements CommandExecutor, TabCompleter
{
    private static final List<String> SUBCOMMANDS = List.of("flush", "count", "scan", "upscale", "heatmap", "test");
    private static final Set<String> MAP_SUBCOMMANDS = Set.of("scan", "upscale", "heatmap", "test");
    private static final List<String> LAYERS = List.of("surface", "surface_x2", "surface_x4");
    private static final List<String> ZOOMS = List.of("x2", "x4");
    private static final List<String> FILTER_GROUPS = List.of("ALL", "LOOT", "KILL", "DEATH");

    private final Fireland m_main;
    private final DataCollector m_dataCollector;
    private final AnalyticsRepository m_repository;
    private final MapCommand m_mapCommand;
    private final HeatmapCommand m_heatmapCommand;

    /**
     * Create the command.
     *
     * @param _main      the plugin, used to schedule tasks and to locate its data folder
     * @param _analytics the analytics components the command works with
     */
    public StatsCommand(Fireland _main, AnalyticsManager _analytics)
    {
        this.m_main = _main;
        this.m_dataCollector = _analytics.getDataCollector();
        this.m_repository = _analytics.getRepository();
        this.m_mapCommand = new MapCommand(_main, _analytics.getMapScanner());
        this.m_heatmapCommand = new HeatmapCommand(_main, m_repository, _analytics.getHeatMapRenderer());
    }

    @Override
    public boolean onCommand(@NotNull CommandSender _sender, @NotNull Command _cmd, @NotNull String _label, String @NotNull [] _args)
    {
        if (_args.length == 0)
        {
            sendUsage(_sender);
            return true;
        }

        switch (_args[0].toLowerCase())
        {
            case "flush" -> handleFlush(_sender);
            case "count" -> handleCount(_sender, _args);
            case "scan" -> m_mapCommand.handleScan(_sender, _args);
            case "upscale" -> m_mapCommand.handleUpscale(_sender, _args);
            case "heatmap" -> m_heatmapCommand.handleHeatmap(_sender, _args);
            case "test" -> m_heatmapCommand.handleTest(_sender, _args);
            default -> sendUsage(_sender);
        }
        return true;
    }

    private void sendUsage(CommandSender _sender)
    {
        _sender.sendMessage("§6/stats flush §7- Sauvegarde les données en attente");
        _sender.sendMessage("§6/stats count [jours] §7- Nombre d'évènements par type");
        _sender.sendMessage("§6/stats scan <monde> <calque> <yMin> <yMax> [x2|x4] §7- Génère la carte du monde");
        _sender.sendMessage("§6/stats upscale <monde> <calque> <x2|x4> §7- Agrandit une carte");
        _sender.sendMessage("§6/stats heatmap <monde> <calque> <ALL|LOOT|KILL|DEATH|type> [jours] §7- Génère une heatmap");
        _sender.sendMessage("§6/stats test <monde> <calque> [rayon] [nombre] §7- Génère une heatmap fictive avec les coffres autour de vous");
    }

    private void handleFlush(CommandSender _sender)
    {
        int size = m_dataCollector.getBufferSize();
        m_dataCollector.flushAsync();
        _sender.sendMessage("§aSauvegarde de " + size + " évènement(s) lancée.");
    }

    private void handleCount(CommandSender _sender, String... _args)
    {
        OptionalInt typedDays = CommandArguments.readInt(_sender, 1, 0, _args);
        if (typedDays.isEmpty())
        {
            return;
        }

        int days = typedDays.getAsInt();
        Bukkit.getScheduler().runTaskAsynchronously(m_main, () ->
        {
            Map<LogType, Integer> counts = m_repository.countByType(days);
            Bukkit.getScheduler().runTask(m_main, () -> sendCounts(_sender, counts, days));
        });
    }

    private void sendCounts(CommandSender _sender, Map<LogType, Integer> _counts, int _days)
    {
        _sender.sendMessage("§6Statistiques" + (_days > 0 ? " des " + _days + " derniers jours" : "") + " :");
        if (_counts.isEmpty())
        {
            _sender.sendMessage("§7Aucune donnée.");
        }
        _counts.forEach((type, count) -> _sender.sendMessage("§7- §e" + type.name() + "§7 : §f" + count));
        int pending = m_dataCollector.getBufferSize();
        if (pending > 0)
        {
            _sender.sendMessage("§7(" + pending + " évènement(s) pas encore sauvegardé(s))");
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender _sender, @NotNull Command _cmd, @NotNull String _label, String @NotNull [] _args)
    {
        String current = _args[_args.length - 1].toLowerCase();
        return listOptions(_args).stream()
                .filter(option -> option.toLowerCase().startsWith(current))
                .toList();
    }

    private static List<String> listOptions(String... _args)
    {
        String subcommand = _args[0].toLowerCase();
        if (_args.length == 1)
        {
            return SUBCOMMANDS;
        }
        if (!MAP_SUBCOMMANDS.contains(subcommand))
        {
            return List.of();
        }
        return switch (_args.length)
        {
            case 2 -> Bukkit.getWorlds().stream().map(World::getName).toList();
            case 3 -> LAYERS;
            case 4 -> listFourthArgument(subcommand);
            case 6 -> "scan".equals(subcommand) ? ZOOMS : List.of();
            default -> List.of();
        };
    }

    private static List<String> listFourthArgument(String _subcommand)
    {
        return switch (_subcommand)
        {
            case "heatmap" -> listFilters();
            case "upscale" -> ZOOMS;
            default -> List.of();
        };
    }

    private static List<String> listFilters()
    {
        List<String> filters = new ArrayList<>(FILTER_GROUPS);
        for (LogType type : LogType.values())
        {
            filters.add(type.name());
        }
        return filters;
    }
}
