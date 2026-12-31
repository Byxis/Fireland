package fr.byxis.fireland.faction.listener;

import fr.byxis.fireland.faction.FactionActions;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.concurrent.Executor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Send a message that starts with {@code !} to the private chat of the faction, as {@code /faction chat} does.
 */
public class FactionChatShortcut implements Listener
{
    private static final String SHORTCUT = "!";

    private final FactionActions m_actions;
    private final Executor m_mainThread;

    /**
     * Create the listener.
     *
     * @param _actions    writes to the faction
     * @param _mainThread runs a task on the main thread
     */
    public FactionChatShortcut(FactionActions _actions, Executor _mainThread)
    {
        this.m_actions = _actions;
        this.m_mainThread = _mainThread;
    }

    /**
     * Keep the message out of the public chat, even when the faction has no chat, so nothing private is ever read by
     * everyone. The plugins that silence a player act before. This does not run on the main thread.
     *
     * @param _event the message
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncChatEvent _event)
    {
        String text = PlainTextComponentSerializer.plainText().serialize(_event.message());
        String message = text.startsWith(SHORTCUT) ? text.substring(SHORTCUT.length()).strip() : "";
        if (message.isEmpty())
        {
            return;
        }
        _event.setCancelled(true);
        Player author = _event.getPlayer();
        m_mainThread.execute(() -> m_actions.chat(author, message));
    }
}
