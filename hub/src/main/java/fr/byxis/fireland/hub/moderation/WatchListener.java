package fr.byxis.fireland.hub.moderation;

import com.destroystokyo.paper.event.player.PlayerStartSpectatingEntityEvent;
import com.destroystokyo.paper.event.player.PlayerStopSpectatingEntityEvent;
import java.util.function.BiConsumer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Follows the gestures of a moderator on a player: a left click sees through their eyes, sneaking stops it, and a right click
 * opens their sheet.
 */
public class WatchListener implements Listener
{
    private final StaffMode m_mode;
    private final Watches m_watches;
    private final BiConsumer<Player, Player> m_openSheet;

    /**
     * Create the listener.
     *
     * @param _mode      who is in the staff mode
     * @param _watches   the watched players
     * @param _openSheet shows to a moderator the sheet of a player
     */
    public WatchListener(StaffMode _mode, Watches _watches, BiConsumer<Player, Player> _openSheet)
    {
        this.m_mode = _mode;
        this.m_watches = _watches;
        this.m_openSheet = _openSheet;
    }

    /**
     * Remember the player that a moderator clicked.
     *
     * @param _event the new view
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onStart(PlayerStartSpectatingEntityEvent _event)
    {
        if (_event.getNewSpectatorTarget() instanceof Player target)
        {
            m_watches.remember(_event.getPlayer(), target);
        }
        else
        {
            m_watches.stop(_event.getPlayer());
        }
    }

    /**
     * Forget the player when the moderator sneaks. The game also stops by itself when the player changes world, and then the
     * moderator keeps following them.
     *
     * @param _event the end of the view
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onStop(PlayerStopSpectatingEntityEvent _event)
    {
        if (_event.getPlayer().isSneaking())
        {
            m_watches.stop(_event.getPlayer());
        }
    }

    /**
     * Forget the player when the moderator goes elsewhere, for example with a command.
     *
     * @param _event the teleport
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent _event)
    {
        m_watches.move(_event.getPlayer(), _event.getTo());
    }

    /**
     * Open the sheet of a player. The click itself is already refused.
     *
     * @param _event the click
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onClick(PlayerInteractEntityEvent _event)
    {
        if (_event.getHand() == EquipmentSlot.HAND && _event.getRightClicked() instanceof Player target
                && m_mode.isInside(_event.getPlayer().getUniqueId()))
        {
            m_openSheet.accept(_event.getPlayer(), target);
        }
    }
}
