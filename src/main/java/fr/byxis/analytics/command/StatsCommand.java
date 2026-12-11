package fr.byxis.analytics.command;

import fr.byxis.analytics.AnalyticsManager;
import fr.byxis.analytics.LogEntry;
import fr.byxis.analytics.LogType;
import fr.byxis.fireland.Fireland;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;

/**
 * Handle the /stats command, used by the admins to read the analytics.
 *
 * Commands:
 * - /stats flush : save the buffered events in the database now.
 * - /stats count [days] : number of events per type.
 * - /stats scan <layer> <yMin> <yMax> : render the world into map_<layer>.png.
 * - /stats heatmap <layer> <ALL|LOOT|KILL|DEATH|type> [days] : draw the events over map_<layer>.png.
 */
public class StatsCommand implements CommandExecutor, TabCompleter
{
    private static final String WORLD = "world";

    private final Fireland m_main;
    private final AnalyticsManager m_analytics;

    public StatsCommand(Fireland _main, AnalyticsManager _analytics)
    {
        this.m_main = _main;
        this.m_analytics = _analytics;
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
        int size = m_analytics.getDataCollector().getBufferSize();
        m_analytics.getDataCollector().flushAsync();
        _sender.sendMessage("§aSauvegarde de " + size + " évènement(s) lancée.");
    }

    private void handleCount(CommandSender _sender, String[] _args)
    {
        Integer days = _args.length >= 2 ? parseInt(_sender, _args[1]) : Integer.valueOf(0);
        if (days == null)
        {
            return;
        }

        Bukkit.getScheduler().runTaskAsynchronously(m_main, () ->
        {
            Map<LogType, Integer> counts = m_analytics.getDataCollector().countByType(days);
            Bukkit.getScheduler().runTask(m_main, () ->
            {
                _sender.sendMessage("§6Statistiques" + (days > 0 ? " des " + days + " derniers jours" : "") + " :");
                if (counts.isEmpty())
                {
                    _sender.sendMessage("§7Aucune donnée.");
                }
                for (Map.Entry<LogType, Integer> entry : counts.entrySet())
                {
                    _sender.sendMessage("§7- §e" + entry.getKey().name() + "§7 : §f" + entry.getValue());
                }
                int pending = m_analytics.getDataCollector().getBufferSize();
                if (pending > 0)
                {
                    _sender.sendMessage("§7(" + pending + " évènement(s) pas encore sauvegardé(s))");
                }
            });
        });
    }

    private void handleScan(CommandSender _sender, String[] _args)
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

        if (m_analytics.getMapScanner().startScan(_args[1], yMin, yMax))
        {
            _sender.sendMessage("§aScan de la carte lancé pour le calque §e" + _args[1] + "§a. Le résultat sera dans map_" + _args[1] + ".png.");
        }
        else
        {
            _sender.sendMessage("§cImpossible de lancer le scan (un scan est déjà en cours ?).");
        }
    }

    private void handleHeatmap(CommandSender _sender, String[] _args)
    {
        if (_args.length < 3)
        {
            _sender.sendMessage("§c/stats heatmap <calque> <ALL|LOOT|KILL|DEATH|type> [jours]");
            return;
        }
        String layer = _args[1];
        String filter = _args[2].toUpperCase();
        Set<LogType> types = LogType.fromFilter(filter);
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
        File output = new File(m_main.getDataFolder(), "heatmap_" + layer + "_" + filter.toLowerCase() + ".png");
        int minX = m_analytics.getMapScanner().getMinX();
        int minZ = m_analytics.getMapScanner().getMinZ();

        _sender.sendMessage("§7Génération de la heatmap...");
        Bukkit.getScheduler().runTaskAsynchronously(m_main, () ->
        {
            List<LogEntry> entries = m_analytics.getDataCollector().loadEntries(WORLD, types, days);
            String result;
            try
            {
                m_analytics.getHeatMapRenderer().generateHeatmap(base, entries, output, minX, minZ);
                result = "§aHeatmap générée avec " + entries.size() + " point(s) : " + output.getName();
            }
            catch (IOException e)
            {
                m_main.getLogger().log(Level.SEVERE, "Could not generate the heatmap", e);
                result = "§cErreur pendant la génération de la heatmap, voir la console.";
            }
            String message = result;
            Bukkit.getScheduler().runTask(m_main, () -> _sender.sendMessage(message));
        });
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
        if (_args.length == 1)
        {
            options.addAll(Arrays.asList("flush", "count", "scan", "heatmap"));
        }
        else if (_args.length == 2 && (_args[0].equalsIgnoreCase("scan") || _args[0].equalsIgnoreCase("heatmap")))
        {
            options.add("surface");
        }
        else if (_args.length == 3 && _args[0].equalsIgnoreCase("heatmap"))
        {
            options.addAll(Arrays.asList("ALL", "LOOT", "KILL", "DEATH"));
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
