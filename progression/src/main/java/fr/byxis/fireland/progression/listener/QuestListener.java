package fr.byxis.fireland.progression.listener;

import fr.byxis.fireland.progression.quest.BlockPlace;
import fr.byxis.fireland.progression.quest.QuestAction;
import fr.byxis.fireland.progression.quest.Quests;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Give the quests of the day to the players who connect, and count the blocks that they use.
 */
public class QuestListener implements Listener
{
    private final Quests m_quests;

    /**
     * Create the listener.
     *
     * @param _quests the quests
     */
    public QuestListener(Quests _quests)
    {
        this.m_quests = _quests;
    }

    /**
     * Give new quests at the first connection of the day.
     *
     * @param _event the connection
     */
    @EventHandler
    public void onJoin(PlayerJoinEvent _event)
    {
        m_quests.refresh(_event.getPlayer());
    }

    /**
     * Count a block. A cancelled click counts too, because the plugin of the loots cancels the ones on its chests.
     *
     * @param _event the click
     */
    @EventHandler
    public void onUse(PlayerInteractEvent _event)
    {
        Block block = _event.getClickedBlock();
        if (_event.getAction() == Action.RIGHT_CLICK_BLOCK && _event.getHand() == EquipmentSlot.HAND && block != null)
        {
            m_quests.record(_event.getPlayer(), new QuestAction.UseBlock(block.getType(),
                    new BlockPlace(block.getWorld().getName(), block.getX(), block.getY(), block.getZ())));
        }
    }
}
