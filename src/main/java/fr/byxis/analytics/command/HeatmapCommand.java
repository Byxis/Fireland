package fr.byxis.analytics.command;

import fr.byxis.analytics.AnalyticsRepository;
import fr.byxis.analytics.LogEntry;
import fr.byxis.analytics.LogType;
import fr.byxis.analytics.tool.HeatMapRenderer;
import fr.byxis.analytics.tool.MapArea;
import fr.byxis.analytics.tool.MapLayer;
import fr.byxis.fireland.Fireland;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;

/**
 * Handle /stats heatmap, which draws the recorded events over a scanned map.
 */
class HeatmapCommand
{
    private static final Logger LOGGER = Logger.getLogger("Fireland");

    private final Fireland m_main;
    private final AnalyticsRepository m_repository;
    private final HeatMapRenderer m_renderer;

    /**
     * Create the handler.
     *
     * @param _main       the plugin, used to schedule tasks, read the map settings and locate its data folder
     * @param _repository the stored events
     * @param _renderer   the renderer that draws the heatmaps
     */
    HeatmapCommand(Fireland _main, AnalyticsRepository _repository, HeatMapRenderer _renderer)
    {
        this.m_main = _main;
        this.m_repository = _repository;
        this.m_renderer = _renderer;
    }

    /**
     * Handle /stats heatmap: draw the recorded events of a world.
     *
     * @param _sender the sender of the command
     * @param _args   all the arguments of /stats
     */
    void handleHeatmap(CommandSender _sender, String... _args)
    {
        if (_args.length < 4)
        {
            _sender.sendMessage("§c/stats heatmap <monde> <calque> <ALL|LOOT|KILL|DEATH|type> [jours]");
            return;
        }
        Optional<World> world = CommandArguments.readWorld(_sender, _args[1]);
        if (world.isEmpty())
        {
            return;
        }
        Set<LogType> types = LogType.fromFilter(_args[3]);
        if (types.isEmpty())
        {
            _sender.sendMessage("§cType inconnu : " + _args[3]);
            return;
        }
        OptionalInt days = CommandArguments.readInt(_sender, 4, 0, _args);
        if (days.isEmpty())
        {
            return;
        }

        draw(_sender, new MapLayer(world.get(), _args[2]), _args[3].toLowerCase(),
                () -> m_repository.loadEntries(world.get().getName(), types, days.getAsInt()));
    }

    private void draw(CommandSender _sender, MapLayer _layer, String _suffix, Supplier<Optional<List<LogEntry>>> _entries)
    {
        File base = new File(m_main.getDataFolder(), _layer.getMapFileName());
        if (!base.exists())
        {
            _sender.sendMessage("§cLa carte " + base.getName() + " n'existe pas, lancez d'abord /stats scan.");
            return;
        }
        Optional<MapArea> area = MapArea.load(m_main.getConfig());
        if (area.isEmpty())
        {
            _sender.sendMessage("§cConfiguration analytics.map invalide, voir la console.");
            return;
        }
        File output = new File(m_main.getDataFolder(), _layer.getHeatmapFileName(_suffix));

        _sender.sendMessage("§7Génération de la heatmap...");
        Bukkit.getScheduler().runTaskAsynchronously(m_main, () ->
        {
            String message = _entries.get()
                    .map(entries -> render(base, output, area.get(), entries))
                    .orElse("§cImpossible de lire les statistiques en base de données, voir la console.");
            Bukkit.getScheduler().runTask(m_main, () -> _sender.sendMessage(message));
        });
    }

    private String render(File _base, File _output, MapArea _area, List<LogEntry> _entries)
    {
        try
        {
            m_renderer.generateHeatmap(_base, _entries, _output, _area);
            return "§aHeatmap générée avec " + _entries.size() + " point(s) : " + _output.getName();
        }
        catch (IOException e)
        {
            LOGGER.log(Level.SEVERE, "Could not generate the heatmap", e);
            return "§cErreur pendant la génération de la heatmap, voir la console.";
        }
    }
}
