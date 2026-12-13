package fr.byxis.fireland.utilities;

import fr.byxis.fireland.Fireland;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Runs a command as the server. Its answer goes to the log, and neither the player nor the staff sees it in the chat.
 */
public final class QuietConsole
{
    private QuietConsole()
    {
    }

    /**
     * Run a command.
     *
     * @param _command the command, without slash
     */
    public static void run(String _command)
    {
        CommandSender sender = Bukkit.createCommandSender(answer -> JavaPlugin.getPlugin(Fireland.class).getLogger()
                .info(PlainTextComponentSerializer.plainText().serialize(answer)));
        Bukkit.dispatchCommand(sender, _command);
    }
}
