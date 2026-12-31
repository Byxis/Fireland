package fr.byxis.fireland.survival.equipment;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.survival.SurvivalLinks;
import java.util.List;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/**
 * The special objects of the players: the lamp, the parachute, the compass and the repair kit.
 */
public class Equipment
{
    private final Plugin m_plugin;
    private final LampTask m_lamps;
    private final LampLights m_lights;
    private final Parachutes m_parachutes;
    private final List<Listener> m_listeners;

    /**
     * Create the part.
     *
     * @param _plugin   the plugin that owns the listeners and the tasks
     * @param _messages the texts
     * @param _items    recognizes the objects
     * @param _settings the values of the file
     * @param _links    what comes from the other modules
     */
    public Equipment(Plugin _plugin, Messages _messages, ItemCatalog _items, EquipmentSettings _settings, SurvivalLinks _links)
    {
        this.m_plugin = _plugin;
        this.m_lamps = new LampTask(_items, _settings.lampDuration());
        this.m_lights = new LampLights(_items, _settings.lampBeam());
        this.m_parachutes = new Parachutes(_items, _settings, _links.isInNest(), _messages);
        this.m_listeners = List.of(m_parachutes,
                new LampListener(_items, _settings.rechargeable(), _messages),
                new CompassListener(_items, _settings.compassDelay(), _links.teammatesOf(), _messages),
                new RepairKitListener(_items, this::repairWeapons));
    }

    /**
     * Repair the weapons of a player. WeaponMechanics only offers a command for it.
     *
     * @param _player the player
     * @return whether the server has the command, the reason is logged if not
     */
    private boolean repairWeapons(Player _player)
    {
        Server server = m_plugin.getServer();
        boolean isKnown = server.dispatchCommand(server.getConsoleSender(), "wm repair " + _player.getName() + " INVENTORY");
        if (!isKnown)
        {
            m_plugin.getLogger().severe("The weapons of " + _player.getName()
                    + " are not repaired: the command wm of WeaponMechanics is missing");
        }
        return isKnown;
    }

    /**
     * Start the listeners and the tasks.
     */
    public void start()
    {
        Server server = m_plugin.getServer();
        m_listeners.forEach(listener -> server.getPluginManager().registerEvents(listener, m_plugin));
        server.getScheduler().runTaskTimer(m_plugin, () -> m_lamps.run(server.getOnlinePlayers()),
                LampTask.PERIOD_TICKS, LampTask.PERIOD_TICKS);
        server.getScheduler().runTaskTimer(m_plugin, () -> m_lights.run(server.getOnlinePlayers()),
                LampLights.PERIOD_TICKS, LampLights.PERIOD_TICKS);
        server.getScheduler().runTaskTimer(m_plugin, () -> m_parachutes.run(server.getOnlinePlayers()),
                Parachutes.PERIOD_TICKS, Parachutes.PERIOD_TICKS);
    }

    /**
     * Close the parachute of a player before they land. Nothing happens if it is not open.
     *
     * @param _player the player
     */
    public void closeParachute(Player _player)
    {
        m_parachutes.close(_player);
    }

    /**
     * Close the open parachutes. Call it when the server stops, because Paper announces no departure to a plugin that stops.
     */
    public void stop()
    {
        m_plugin.getServer().getOnlinePlayers().forEach(m_parachutes::close);
    }
}
