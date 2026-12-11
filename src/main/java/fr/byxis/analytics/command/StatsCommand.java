package fr.byxis.analytics.command;

import fr.byxis.analytics.AnalyticsManager;
import fr.byxis.analytics.AnalyticsRepository;
import fr.byxis.analytics.DataCollector;
import fr.byxis.analytics.LogEntry;
import fr.byxis.analytics.LogType;
import fr.byxis.analytics.tool.AsyncMapScanner;
import fr.byxis.analytics.tool.HeatMapRenderer;
import fr.byxis.fireland.Fireland;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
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
 *     <li>/stats scan &lt;layer&gt; &lt;yMin&gt; &lt;yMax&gt;: render the world into map_&lt;layer&gt;.png.</li>
 *     <li>/stats heatmap &lt;layer&gt; &lt;ALL|LOOT|KILL|DEATH|type&gt; [days]: draw the events over
 *     map_&lt;layer&gt;.png.</li>
 * </ul>
 */
public class StatsCommand implements CommandExecutor, TabCompleter
{
    private static final Logger LOGGER = Logger.getLogger("Fireland");
    private static final String WORLD = "world";
    private static final List<String> SUBCOMMANDS = List.of("flush", "count", "scan", "heatmap");
    private static final List<String> FILTER_GROUPS = List.of("ALL", "LOOT", "KILL", "DEATH");

    private final Fireland m_main;
    private final DataCollector m_dataCollector;
    private final AnalyticsRepository m_repository;
    private final AsyncMapScanner m_mapScanner;
    private final HeatMapRenderer m_heatMapRenderer;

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
        this.m_mapScanner = _analytics.getMapScanner();
        this.m_heatMapRenderer = _analytics.getHeatMapRenderer();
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
            case "scan" -> handleScan(_sender, _args);
            case "heatmap" -> handleHeatmap(_sender, _args);
            default -> sendUsage(_sender);
        }
        return true;
    }

    private void sendUsage(CommandSender _sender)
    {
        _sender.sendMessage("§6/stats flush §7- Sauvegarde les données en attente");
        _sender.sendMessage("§6/stats count [jours] §7- Nombre d'évènements par type");
        _sender.sendMessage("§6/stats scan <calque> <yMin> <yMax> §7- Génère la carte du monde");
        _sender.sendMessage("§6/stats heatmap <calque> <ALL|LOOT|KILL|DEATH|type> [jours] §7- Génère une heatmap");
    }

    private void handleFlush(CommandSender _sender)
    {
        int size = m_dataCollector.getBufferSize();
        m_dataCollector.flushAsync();
        _sender.sendMessage("§aSauvegarde de " + size + " évènement(s) lancée.");
    }

    private void handleCount(CommandSender _sender, String... _args)
    {
        Integer days = _args.length >= 2 ? parseInt(_sender, _args[1]) : Integer.valueOf(0);
        if (days == null)
        {
            return;
        }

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

    private void handleScan(CommandSender _sender, String... _args)
    {
        if (_args.length < 4)
        {
            _sender.sendMessage("§c/stats scan <calque> <yMin> <yMax>");
            return;
        }
        Integer yMin = parseInt(_sender, _args[2]);
        Integer yMax = parseInt(_sender, _args[3]);
        if (yMin == null || yMax == null)
        {
            return;
        }
        if (yMin > yMax)
        {
            _sender.sendMessage("§cyMin doit être inférieur à yMax.");
            return;
        }

        String layer = _args[1];
        if (m_mapScanner.startScan(layer, yMin, yMax))
        {
            _sender.sendMessage("§aScan de la carte lancé pour le calque §e" + layer + "§a. Le résultat sera dans map_" + layer + ".png.");
        }
        else
        {
            _sender.sendMessage("§cImpossible de lancer le scan (un scan est déjà en cours ?).");
        }
    }

    private void handleHeatmap(CommandSender _sender, String... _args)
    {
        if (_args.length < 3)
        {
            _sender.sendMessage("§c/stats heatmap <calque> <ALL|LOOT|KILL|DEATH|type> [jours]");
            return;
        }
        String layer = _args[1];
        Set<LogType> types = LogType.fromFilter(_args[2]);
        if (types.isEmpty())
        {
            _sender.sendMessage("§cType inconnu : " + _args[2]);
            return;
        }
        Integer days = _args.length >= 4 ? parseInt(_sender, _args[3]) : Integer.valueOf(0);
        if (days == null)
        {
            return;
        }

        File base = new File(m_main.getDataFolder(), "map_" + layer + ".png");
        if (!base.exists())
        {
            _sender.sendMessage("§cLa carte map_" + layer + ".png n'existe pas, lancez d'abord /stats scan.");
            return;
        }
        File output = new File(m_main.getDataFolder(), "heatmap_" + layer + "_" + _args[2].toLowerCase() + ".png");

        _sender.sendMessage("§7Génération de la heatmap...");
        Bukkit.getScheduler().runTaskAsynchronously(m_main, () ->
        {
            String message = renderHeatmap(base, output, types, days);
            Bukkit.getScheduler().runTask(m_main, () -> _sender.sendMessage(message));
        });
    }

    private String renderHeatmap(File _base, File _output, Set<LogType> _types, int _days)
    {
        List<LogEntry> entries = m_repository.loadEntries(WORLD, _types, _days);
        int pointCount = entries.size();
        try
        {
            m_heatMapRenderer.generateHeatmap(_base, entries, _output, m_mapScanner.getMinX(), m_mapScanner.getMinZ());
            return "§aHeatmap générée avec " + pointCount + " point(s) : " + _output.getName();
        }
        catch (IOException e)
        {
            LOGGER.log(Level.SEVERE, "Could not generate the heatmap", e);
            return "§cErreur pendant la génération de la heatmap, voir la console.";
        }
    }

    private Integer parseInt(CommandSender _sender, String _value)
    {
        try
        {
            return Integer.parseInt(_value);
        }
        catch (NumberFormatException e)
        {
            _sender.sendMessage("§c" + _value + " n'est pas un nombre.");
            return null;
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender _sender, @NotNull Command _cmd, @NotNull String _label, String @NotNull [] _args)
    {
        List<String> options = new ArrayList<>();
        String subcommand = _args[0];
        if (_args.length == 1)
        {
            options.addAll(SUBCOMMANDS);
        }
        else if (_args.length == 2 && ("scan".equalsIgnoreCase(subcommand) || "heatmap".equalsIgnoreCase(subcommand)))
        {
            options.add("surface");
        }
        else if (_args.length == 3 && "heatmap".equalsIgnoreCase(subcommand))
        {
            options.addAll(FILTER_GROUPS);
            for (LogType type : LogType.values())
            {
                options.add(type.name());
            }
        }

        String current = _args[_args.length - 1].toLowerCase();
        options.removeIf(option -> !option.toLowerCase().startsWith(current));
        return options;
    }
}
