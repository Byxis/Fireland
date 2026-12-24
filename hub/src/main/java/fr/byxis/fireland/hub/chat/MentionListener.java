package fr.byxis.fireland.hub.chat;

import fr.byxis.fireland.hub.HubPermission;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.Set;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Show the mentions of the chat in color, and warn the mentioned players with a note. The chat is read outside the main
 * thread.
 */
public class MentionListener implements Listener
{
    private static final Sound NOTE =
            Sound.sound(org.bukkit.Sound.BLOCK_NOTE_BLOCK_HARP, Sound.Source.PLAYER, 1, 1.2f);

    private final Server m_server;

    /**
     * Create the listener.
     *
     * @param _server the server, which knows the connected players
     */
    public MentionListener(Server _server)
    {
        this.m_server = _server;
    }

    /**
     * Put the mentions in color. A message without mention stays as it was signed by its author.
     *
     * @param _event the message
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncChatEvent _event)
    {
        Component message = _event.message();
        Component highlighted = findMentionable(_event.getPlayer()).highlight(message);
        if (!highlighted.equals(message))
        {
            _event.message(highlighted);
        }
    }

    /**
     * Warn the mentioned players, once the other plugins decided who receives the message.
     *
     * @param _event the message
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSent(AsyncChatEvent _event)
    {
        Player author = _event.getPlayer();
        Mentions mentions = findMentionable(author);
        String text = PlainTextComponentSerializer.plainText().serialize(_event.message());
        Set<String> names = mentions.findNames(text);
        boolean isForEveryone = mentions.isForEveryone(text);
        _event.viewers().stream()
                .filter(Player.class::isInstance)
                .map(Player.class::cast)
                .filter(reader -> !reader.equals(author))
                .filter(reader -> isForEveryone || names.contains(reader.getName()))
                .forEach(reader -> reader.playSound(NOTE, Sound.Emitter.self()));
    }

    private Mentions findMentionable(Player _author)
    {
        return new Mentions(
                m_server.getOnlinePlayers().stream().filter(_author::canSee).map(Player::getName).toList(),
                _author.hasPermission(HubPermission.CHAT_EVERYONE.path()));
    }
}
