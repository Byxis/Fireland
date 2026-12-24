package fr.byxis.fireland.nest.listener;

import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.entry.Doorway;
import fr.byxis.fireland.nest.entry.EntryMessages;
import fr.byxis.fireland.nest.entry.NestFrames;
import fr.byxis.fireland.nest.entry.Refusal;
import fr.byxis.fireland.nest.expedition.Expedition;
import fr.byxis.fireland.nest.expedition.ExpeditionService;
import fr.byxis.fireland.nest.file.Nests;
import fr.byxis.fireland.nest.menu.NestMenu;
import java.util.Optional;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Opens a nest, or the menu of the group, when a player clicks its frame.
 */
public class FrameListener implements Listener
{
    private final NestFrames m_frames;
    private final Nests m_nests;
    private final ExpeditionService m_expeditions;
    private final Doorway m_doorway;
    private final NestMenu m_menu;
    private final EntryMessages m_refusals;

    /**
     * Create the listener.
     *
     * @param _frames      recognizes the frames
     * @param _nests       the nests
     * @param _expeditions the groups
     * @param _doorway     the way in
     * @param _menu        the menu of a group
     * @param _refusals    explains the refusals
     */
    public FrameListener(NestFrames _frames, Nests _nests, ExpeditionService _expeditions, Doorway _doorway,
            NestMenu _menu, EntryMessages _refusals)
    {
        this.m_frames = _frames;
        this.m_nests = _nests;
        this.m_expeditions = _expeditions;
        this.m_doorway = _doorway;
        this.m_menu = _menu;
        this.m_refusals = _refusals;
    }

    /**
     * Answer a click on a frame. The item of a marked frame never turns.
     *
     * @param _event the click
     */
    @EventHandler
    public void onClick(PlayerInteractEntityEvent _event)
    {
        if (!(_event.getRightClicked() instanceof ItemFrame frame))
        {
            return;
        }
        m_frames.nestOf(frame).ifPresent(id ->
        {
            _event.setCancelled(true);
            if (_event.getHand() == EquipmentSlot.HAND)
            {
                open(_event.getPlayer(), id);
            }
        });
    }

    private void open(Player _player, String _id)
    {
        Optional<Expedition> group = m_expeditions.of(_player.getUniqueId());
        Optional<Nest> nest = m_nests.find(_id);
        if (group.isPresent())
        {
            m_menu.open(_player, group.get());
        }
        else if (nest.isPresent())
        {
            m_doorway.enter(_player, nest.get());
        }
        else
        {
            m_refusals.refuse(_player, Refusal.Reason.CLOSED);
        }
    }
}
