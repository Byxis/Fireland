package fr.byxis.fireland.hub.building;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import java.util.Comparator;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Floating texts that the builders leave for each other, such as "a burnt truck here". They have a hidden mark, so an update
 * never brings them to the players.
 */
public class BuildNotes
{
    private static final double REACH = 10;
    private static final double HEIGHT = 1.5;

    private final BuildMode m_mode;
    private final NamespacedKey m_key;
    private final Messages m_messages;

    /**
     * Create the notes.
     *
     * @param _plugin   the plugin that marks them
     * @param _mode     tells who builds
     * @param _messages the texts
     */
    public BuildNotes(Plugin _plugin, BuildMode _mode, Messages _messages)
    {
        this.m_mode = _mode;
        this.m_key = new NamespacedKey(_plugin, "build-note");
        this.m_messages = _messages;
    }

    /**
     * Leave a note where a builder stands.
     *
     * @param _player the builder, who signs it
     * @param _text   what it says
     */
    public void add(Player _player, String _text)
    {
        if (!m_mode.isInside(_player))
        {
            m_messages.error(_player, HubMessage.BUILD_OUTSIDE);
            return;
        }
        _player.getWorld().spawn(_player.getLocation().add(0, HEIGHT, 0), TextDisplay.class, note ->
        {
            note.text(Component.text(_text));
            note.setBillboard(Display.Billboard.CENTER);
            note.getPersistentDataContainer().set(m_key, PersistentDataType.STRING, _player.getName());
        });
        m_messages.success(_player, HubMessage.NOTE_ADDED);
    }

    /**
     * Remove the nearest note, whoever wrote it.
     *
     * @param _player the builder
     */
    public void removeNearest(Player _player)
    {
        if (!m_mode.isInside(_player))
        {
            m_messages.error(_player, HubMessage.BUILD_OUTSIDE);
            return;
        }
        Optional<TextDisplay> nearest = _player.getWorld().getNearbyEntitiesByType(TextDisplay.class, _player.getLocation(), REACH)
                .stream().filter(note -> note.getPersistentDataContainer().has(m_key))
                .min(Comparator.comparingDouble(note -> note.getLocation().distanceSquared(_player.getLocation())));
        if (nearest.isEmpty())
        {
            m_messages.error(_player, HubMessage.NOTE_NONE);
            return;
        }
        nearest.get().remove();
        m_messages.success(_player, HubMessage.NOTE_REMOVED);
    }
}
