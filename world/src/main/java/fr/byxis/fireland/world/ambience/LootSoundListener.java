package fr.byxis.fireland.world.ambience;

import java.util.Map;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Play a sound when a player opens a block used as a container.
 */
public class LootSoundListener implements Listener
{
    private static final float VOLUME = 0.5f;

    private final Map<Material, LootSound> m_sounds;

    /**
     * Create the listener.
     *
     * @param _sounds the sound of each block
     */
    public LootSoundListener(Map<Material, LootSound> _sounds)
    {
        this.m_sounds = Map.copyOf(_sounds);
    }

    /**
     * Play the sound of the block. A cancelled click counts too, because PhatLoots cancels the click that opens a loot.
     *
     * @param _event the click
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onClick(PlayerInteractEvent _event)
    {
        Block block = _event.getClickedBlock();
        if (_event.getAction() != Action.RIGHT_CLICK_BLOCK || _event.getHand() != EquipmentSlot.HAND || block == null)
        {
            return;
        }
        LootSound sound = m_sounds.get(block.getType());
        if (sound != null)
        {
            block.getWorld().playSound(_event.getPlayer().getLocation(), sound.sound(), SoundCategory.PLAYERS, VOLUME,
                    sound.pitch());
        }
    }
}
