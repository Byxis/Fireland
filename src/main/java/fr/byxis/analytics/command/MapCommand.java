package fr.byxis.analytics.command;

import fr.byxis.analytics.tool.AsyncMapScanner;
import fr.byxis.analytics.tool.ImageUpscaler;
import fr.byxis.analytics.tool.MapArea;
import fr.byxis.analytics.tool.MapLayer;
import fr.byxis.fireland.Fireland;
import java.io.File;
import java.io.IOException;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;

/**
 * Handle the /stats subcommands that make the map images: scan draws a world, and upscale enlarges a drawn map.
 */
class MapCommand
{
    private static final Logger LOGGER = Logger.getLogger("Fireland");
    private static final int LARGE_IMAGE_SIDE = 5000;

    private final Fireland m_main;
    private final AsyncMapScanner m_scanner;
    private final ImageUpscaler m_upscaler = new ImageUpscaler();

    /**
     * Create the handler.
     *
     * @param _main    the plugin, used to schedule tasks, read the map settings and locate its data folder
     * @param _scanner the scanner that draws the worlds
     */
    MapCommand(Fireland _main, AsyncMapScanner _scanner)
    {
        this.m_main = _main;
        this.m_scanner = _scanner;
    }

    /**
     * Handle /stats scan: draw a world seen from above.
     *
     * @param _sender the sender of the command
     * @param _args   all the arguments of /stats
     */
    void handleScan(CommandSender _sender, String... _args)
    {
        if (_args.length < 5)
        {
            _sender.sendMessage("§c/stats scan <monde> <calque> <yMin> <yMax> [x2|x4]");
            return;
        }
        Optional<World> world = CommandArguments.readWorld(_sender, _args[1]);
        OptionalInt yMin = CommandArguments.readInt(_sender, 3, 0, _args);
        OptionalInt yMax = CommandArguments.readInt(_sender, 4, 0, _args);
        OptionalInt zoom = CommandArguments.readZoom(_sender, 5, _args);
        if (world.isEmpty() || yMin.isEmpty() || yMax.isEmpty() || zoom.isEmpty())
        {
            return;
        }
        if (yMin.getAsInt() > yMax.getAsInt())
        {
            _sender.sendMessage("§cyMin doit être inférieur à yMax.");
            return;
        }

        startScan(_sender, new MapLayer(world.get(), _args[2]), yMin.getAsInt(), yMax.getAsInt(), zoom.getAsInt());
    }

    private void startScan(CommandSender _sender, MapLayer _layer, int _yMin, int _yMax, int _zoom)
    {
        Optional<MapArea> settings = MapArea.load(m_main.getConfig());
        if (settings.isEmpty())
        {
            _sender.sendMessage("§cConfiguration analytics.map invalide, voir la console.");
            return;
        }
        MapArea area = settings.get().withZoom(_zoom);
        String size = area.getWidth() + " x " + area.getHeight() + " pixels";
        int side = Math.max(area.getWidth(), area.getHeight());
        if (side > MapArea.MAX_IMAGE_SIDE)
        {
            _sender.sendMessage("§cImage trop grande : " + size + ", maximum " + MapArea.MAX_IMAGE_SIDE + " par côté.");
            return;
        }
        if (!m_scanner.startScan(_layer, area, _yMin, _yMax, new ScanFeedback(_sender, _layer.getMapFileName())))
        {
            _sender.sendMessage("§cImpossible de lancer le scan : un scan est déjà en cours.");
            return;
        }

        _sender.sendMessage("§aScan lancé (" + size + "). Le résultat sera dans §e" + _layer.getMapFileName() + "§a.");
        if (side > LARGE_IMAGE_SIDE)
        {
            _sender.sendMessage("§6Attention : cette image est très grande, le scan sera long et utilisera beaucoup de mémoire.");
        }
    }

    /**
     * Handle /stats upscale: enlarge a scanned map into a new file.
     *
     * @param _sender the sender of the command
     * @param _args   all the arguments of /stats
     */
    void handleUpscale(CommandSender _sender, String... _args)
    {
        if (_args.length < 4)
        {
            _sender.sendMessage("§c/stats upscale <monde> <calque> <x2|x4>");
            return;
        }
        Optional<World> world = CommandArguments.readWorld(_sender, _args[1]);
        OptionalInt factor = CommandArguments.readZoom(_sender, 3, _args);
        if (world.isEmpty() || factor.isEmpty())
        {
            return;
        }
        MapLayer layer = new MapLayer(world.get(), _args[2]);
        File input = new File(m_main.getDataFolder(), layer.getMapFileName());
        if (!input.exists())
        {
            _sender.sendMessage("§cLa carte " + input.getName() + " n'existe pas, lancez d'abord /stats scan.");
            return;
        }
        File output = new File(m_main.getDataFolder(), layer.upscaled(factor.getAsInt()).getMapFileName());

        _sender.sendMessage("§7Agrandissement de la carte...");
        Bukkit.getScheduler().runTaskAsynchronously(m_main, () ->
        {
            String message = upscale(input, output, factor.getAsInt());
            Bukkit.getScheduler().runTask(m_main, () -> _sender.sendMessage(message));
        });
    }

    private String upscale(File _input, File _output, int _factor)
    {
        try
        {
            if (m_upscaler.upscale(_input, _output, _factor))
            {
                return "§aCarte agrandie : " + _output.getName();
            }
            return "§cLa carte agrandie dépasserait " + MapArea.MAX_IMAGE_SIDE + " pixels par côté.";
        }
        catch (IOException e)
        {
            LOGGER.log(Level.SEVERE, "Could not enlarge the map", e);
            return "§cErreur pendant l'agrandissement de la carte, voir la console.";
        }
    }
}
