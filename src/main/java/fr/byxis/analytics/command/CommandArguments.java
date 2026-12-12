package fr.byxis.analytics.command;

import java.util.Optional;
import java.util.OptionalInt;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.CommandSender;

/**
 * Read typed values from the arguments of a command, and tell the sender when a value is invalid.
 */
final class CommandArguments
{
    private CommandArguments()
    {
    }

    /**
     * Read a whole number.
     *
     * @param _sender  the sender of the command
     * @param _index   the position of the argument
     * @param _default the value used when the argument was not typed
     * @param _args    all the arguments of the command
     * @return the number, or empty if the argument is not a whole number
     */
    static OptionalInt readInt(CommandSender _sender, int _index, int _default, String... _args)
    {
        if (_args.length <= _index)
        {
            return OptionalInt.of(_default);
        }
        try
        {
            return OptionalInt.of(Integer.parseInt(_args[_index]));
        }
        catch (NumberFormatException e)
        {
            _sender.sendMessage("§c" + _args[_index] + " n'est pas un nombre.");
            return OptionalInt.empty();
        }
    }

    /**
     * Read how many times larger an image must be: x2 or x4, with or without the x.
     *
     * @param _sender the sender of the command
     * @param _index  the position of the argument
     * @param _args   all the arguments of the command
     * @return the zoom, 1 if the argument was not typed, or empty if it is not a known zoom
     */
    static OptionalInt readZoom(CommandSender _sender, int _index, String... _args)
    {
        if (_args.length <= _index)
        {
            return OptionalInt.of(1);
        }
        return switch (_args[_index].toLowerCase())
        {
            case "x2", "2" -> OptionalInt.of(2);
            case "x4", "4" -> OptionalInt.of(4);
            default ->
            {
                _sender.sendMessage("§cAgrandissement inconnu : " + _args[_index] + " (x2 ou x4).");
                yield OptionalInt.empty();
            }
        };
    }

    /**
     * Find a loaded world by its name.
     *
     * @param _sender the sender of the command
     * @param _name   the typed name
     * @return the world, or empty if no loaded world has this name
     */
    static Optional<World> readWorld(CommandSender _sender, String _name)
    {
        Optional<World> world = Optional.ofNullable(Bukkit.getWorld(_name));
        if (world.isEmpty())
        {
            _sender.sendMessage("§cMonde inconnu ou non chargé : " + _name);
        }
        return world;
    }
}
