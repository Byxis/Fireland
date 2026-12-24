package fr.byxis.fireland.nest.entry;

import java.util.Optional;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.ItemFrame;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * The frames that open the nests. The name of the nest is in the hidden data of the frame, so no item can imitate it.
 */
public class NestFrames
{
    private final NamespacedKey m_key;

    /**
     * Create the access to the frames.
     *
     * @param _plugin the plugin that owns the hidden data
     */
    public NestFrames(Plugin _plugin)
    {
        this.m_key = new NamespacedKey(_plugin, "nest");
    }

    /**
     * Make a frame an entrance.
     *
     * @param _frame the frame
     * @param _nest  the identifier of the nest
     */
    public void mark(ItemFrame _frame, String _nest)
    {
        _frame.getPersistentDataContainer().set(m_key, PersistentDataType.STRING, _nest);
    }

    /**
     * Get the nest of a frame.
     *
     * @param _frame the frame
     * @return the identifier of the nest, or empty if the frame is an ordinary one
     */
    public Optional<String> nestOf(ItemFrame _frame)
    {
        return Optional.ofNullable(_frame.getPersistentDataContainer().get(m_key, PersistentDataType.STRING));
    }
}
