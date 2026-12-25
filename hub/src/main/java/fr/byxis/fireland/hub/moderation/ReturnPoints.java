package fr.byxis.fireland.hub.moderation;

import fr.byxis.fireland.common.place.Place;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * The return points, kept on the players themselves. The server writes them in the same file as the inventory and the
 * position, so a crash can never separate them.
 */
public class ReturnPoints
{
    private final NamespacedKey m_key;
    private final NamespacedKey m_world;
    private final NamespacedKey m_x;
    private final NamespacedKey m_y;
    private final NamespacedKey m_z;
    private final NamespacedKey m_yaw;
    private final NamespacedKey m_pitch;
    private final NamespacedKey m_mode;
    private final NamespacedKey m_flight;
    private final Logger m_logger;

    /**
     * Create the access.
     *
     * @param _plugin the plugin that owns the data
     * @param _name   the name of the data on the players, one for each mode
     */
    public ReturnPoints(Plugin _plugin, String _name)
    {
        this.m_key = new NamespacedKey(_plugin, _name);
        this.m_world = new NamespacedKey(_plugin, "world");
        this.m_x = new NamespacedKey(_plugin, "x");
        this.m_y = new NamespacedKey(_plugin, "y");
        this.m_z = new NamespacedKey(_plugin, "z");
        this.m_yaw = new NamespacedKey(_plugin, "yaw");
        this.m_pitch = new NamespacedKey(_plugin, "pitch");
        this.m_mode = new NamespacedKey(_plugin, "mode");
        this.m_flight = new NamespacedKey(_plugin, "flight");
        this.m_logger = _plugin.getLogger();
    }

    /**
     * Write a return point on a player.
     *
     * @param _player the player
     * @param _place  where they come back to
     */
    public void write(Player _player, Place _place)
    {
        PersistentDataContainer player = _player.getPersistentDataContainer();
        PersistentDataContainer point = player.getAdapterContext().newPersistentDataContainer();
        point.set(m_world, PersistentDataType.STRING, _place.world());
        point.set(m_x, PersistentDataType.DOUBLE, _place.x());
        point.set(m_y, PersistentDataType.DOUBLE, _place.y());
        point.set(m_z, PersistentDataType.DOUBLE, _place.z());
        point.set(m_yaw, PersistentDataType.FLOAT, _place.yaw());
        point.set(m_pitch, PersistentDataType.FLOAT, _place.pitch());
        point.set(m_mode, PersistentDataType.STRING, _player.getGameMode().name());
        point.set(m_flight, PersistentDataType.STRING, Flight.of(_player).name());
        player.set(m_key, PersistentDataType.TAG_CONTAINER, point);
    }

    /**
     * Tell if a player has a return point, readable or not.
     *
     * @param _player the player
     * @return whether the mode is not finished for them
     */
    public boolean isKept(Player _player)
    {
        return _player.getPersistentDataContainer().getKeys().contains(m_key);
    }

    /**
     * Read the return point of a player.
     *
     * @param _player the player
     * @return the point, or {@link ReturnPoint#UNKNOWN} if it cannot be read
     */
    public ReturnPoint read(Player _player)
    {
        try
        {
            PersistentDataContainer point = Optional.ofNullable(_player.getPersistentDataContainer()
                    .get(m_key, PersistentDataType.TAG_CONTAINER)).orElseThrow(IllegalArgumentException::new);
            Place place = new Place(read(point, m_world, PersistentDataType.STRING),
                    read(point, m_x, PersistentDataType.DOUBLE), read(point, m_y, PersistentDataType.DOUBLE),
                    read(point, m_z, PersistentDataType.DOUBLE), read(point, m_yaw, PersistentDataType.FLOAT),
                    read(point, m_pitch, PersistentDataType.FLOAT));
            return new ReturnPoint(Optional.of(place),
                    GameMode.valueOf(read(point, m_mode, PersistentDataType.STRING)),
                    Flight.valueOf(read(point, m_flight, PersistentDataType.STRING)));
        }
        catch (IllegalArgumentException _exception)
        {
            m_logger.log(Level.WARNING, _exception, () -> "The return point of " + _player.getName() + " cannot be read");
            return ReturnPoint.UNKNOWN;
        }
    }

    private static <T> T read(PersistentDataContainer _point, NamespacedKey _key, PersistentDataType<?, T> _type)
    {
        T value = _point.get(_key, _type);
        if (value == null)
        {
            throw new IllegalArgumentException("Missing value " + _key.getKey());
        }
        return value;
    }

    /**
     * Forget the return point of a player.
     *
     * @param _player the player
     */
    public void remove(Player _player)
    {
        _player.getPersistentDataContainer().remove(m_key);
    }
}
