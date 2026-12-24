package fr.byxis.fireland.faction.listener;

import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Perk;
import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Write the name of the faction, in its color, before the messages of its members.
 */
public class FactionChatListener implements Listener
{
    private static final String SEPARATOR = " > ";

    private final Factions m_factions;

    /**
     * Create the listener.
     *
     * @param _factions the factions
     */
    public FactionChatListener(Factions _factions)
    {
        this.m_factions = _factions;
    }

    /**
     * Add the name, before what the other plugins write. This does not run on the main thread.
     *
     * @param _event the message
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent _event)
    {
        m_factions.factionOf(_event.getPlayer().getUniqueId())
                .filter(faction -> faction.owns(Perk.CHAT_PREFIX))
                .ifPresent(faction ->
                {
                    Component prefix = Component.text(faction.name() + SEPARATOR, faction.color().text());
                    ChatRenderer renderer = _event.renderer();
                    _event.renderer((source, name, message, viewer) -> Component.textOfChildren(prefix,
                            renderer.render(source, name, message, viewer)));
                });
    }
}
