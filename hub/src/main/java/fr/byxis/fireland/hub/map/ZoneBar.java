package fr.byxis.fireland.hub.map;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.building.BuildMode;
import java.util.Optional;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Writes above the hotbar of each builder the zone where they stand, because nothing outside a zone reaches the players.
 */
public class ZoneBar
{
    /** How often {@link #run} is called, so the text never fades. */
    public static final long PERIOD_TICKS = 20;

    private final BuildMode m_mode;
    private final MapZones m_zones;
    private final Function<Player, Optional<Component>> m_hints;
    private final Messages m_messages;

    /**
     * Create the bar.
     *
     * @param _mode     tells who builds
     * @param _zones    every zone
     * @param _hints    tells a builder who chooses corners what to do
     * @param _messages the texts
     */
    public ZoneBar(BuildMode _mode, MapZones _zones, Function<Player, Optional<Component>> _hints, Messages _messages)
    {
        this.m_mode = _mode;
        this.m_zones = _zones;
        this.m_hints = _hints;
        this.m_messages = _messages;
    }

    /**
     * Write the text of every builder.
     */
    public void run()
    {
        for (Player player : Bukkit.getOnlinePlayers())
        {
            if (m_mode.isInside(player))
            {
                player.sendActionBar(m_hints.apply(player).orElseGet(() -> textOf(player)));
            }
        }
    }

    private Component textOf(Player _player)
    {
        Optional<MapZone> zone = m_zones.at(_player.getLocation().getBlockX(), _player.getLocation().getBlockZ());
        return zone.map(found -> m_messages.text(_player, HubMessage.ZONE_BAR, MapZone.placeholder(found.name()),
                Placeholder.component("state", m_messages.text(_player, found.state().title()))))
                .orElseGet(() -> m_messages.text(_player, HubMessage.ZONE_BAR_OUTSIDE));
    }
}
