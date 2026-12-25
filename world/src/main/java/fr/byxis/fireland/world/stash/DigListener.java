package fr.byxis.fireland.world.stash;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.world.ClickPause;
import fr.byxis.fireland.world.WorldMessage;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Starts the digging when a player uses the shovel on a stash.
 */
public class DigListener implements Listener
{
    private final Stashes m_stashes;
    private final Diggings m_diggings;
    private final Messages m_messages;
    private final ClickPause m_pause;

    /**
     * Create the listener.
     *
     * @param _stashes  the stashes
     * @param _diggings the players who dig
     * @param _messages the texts
     * @param _pause    ignores the clicks of a button that stays pressed
     */
    public DigListener(Stashes _stashes, Diggings _diggings, Messages _messages, ClickPause _pause)
    {
        this.m_stashes = _stashes;
        this.m_diggings = _diggings;
        this.m_messages = _messages;
        this.m_pause = _pause;
    }

    /**
     * Dig the clicked stash. The shovel never makes a path in the grass, in either hand. A click that WorldGuard cancelled
     * counts too, because digging changes no block.
     *
     * @param _event the click
     */
    @EventHandler
    public void onClick(PlayerInteractEvent _event)
    {
        if (_event.getAction() != Action.RIGHT_CLICK_BLOCK || _event.getClickedBlock() == null)
        {
            return;
        }
        boolean isShovel = m_diggings.isShovel(_event.getItem());
        if (isShovel)
        {
            _event.setUseItemInHand(Event.Result.DENY);
        }
        if (_event.getHand() == EquipmentSlot.HAND)
        {
            m_stashes.clickedFrom(StashPlace.of(_event.getClickedBlock()))
                    .ifPresent(place -> use(_event.getPlayer(), place, isShovel));
        }
    }

    private void use(Player _player, StashPlace _place, boolean _isShovel)
    {
        if (m_pause.isPaused(_player))
        {
            return;
        }
        if (_isShovel)
        {
            m_diggings.start(_player, _place);
        }
        else
        {
            m_messages.info(_player, WorldMessage.STASH_SHOVEL_NEEDED);
        }
    }
}
