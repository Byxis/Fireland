package fr.byxis.fireland.nest.listener;

import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.nest.definition.NestKey;
import fr.byxis.fireland.nest.expedition.Expedition;
import fr.byxis.fireland.nest.expedition.ExpeditionService;
import fr.byxis.fireland.nest.expedition.NestWorld;
import java.util.Optional;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Door;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Opens the side room of a nest with its key, once the expedition has started. The key breaks only when the door opens.
 */
public class KeyListener implements Listener
{
    /** The file can name the other half of a double door. */
    private static final double REACH = 1;

    private final ExpeditionService m_expeditions;
    private final NestWorld m_world;
    private final ItemCatalog m_items;

    /**
     * Create the listener.
     *
     * @param _expeditions the groups
     * @param _world       the world of the nests
     * @param _items       recognizes the keys
     */
    public KeyListener(ExpeditionService _expeditions, NestWorld _world, ItemCatalog _items)
    {
        this.m_expeditions = _expeditions;
        this.m_world = _world;
        this.m_items = _items;
    }

    /**
     * Use a key on a door.
     *
     * @param _event the click
     */
    @EventHandler
    public void onClick(PlayerInteractEvent _event)
    {
        Block block = _event.getClickedBlock();
        ItemStack item = _event.getItem();
        if (_event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null || block.getType() != Material.IRON_DOOR
                || item == null || !block.getWorld().equals(m_world.get()))
        {
            return;
        }
        Optional<NestKey> key = m_expeditions.of(_event.getPlayer().getUniqueId())
                .filter(group -> group.state() != Expedition.State.HALL)
                .flatMap(group -> Optional.ofNullable(group.nest().key()));
        if (key.isPresent() && m_items.identify(item).equals(key.map(NestKey::item)) && isNear(block, key.get()))
        {
            _event.setCancelled(true);
            open(block, _event.getPlayer(), item);
        }
    }

    private boolean isNear(Block _door, NestKey _key)
    {
        Location expected = _key.door().toLocation(m_world.get());
        Block other = _door.getRelative(isTop(_door) ? BlockFace.DOWN : BlockFace.UP);
        return _door.getLocation().distance(expected) <= REACH || other.getLocation().distance(expected) <= REACH;
    }

    private static boolean isTop(Block _door)
    {
        return ((Door) _door.getBlockData()).getHalf() == Bisected.Half.TOP;
    }

    private static void open(Block _block, Player _player, ItemStack _key)
    {
        Door door = (Door) _block.getBlockData();
        if (door.isOpen())
        {
            return;
        }
        door.setOpen(true);
        _block.setBlockData(door);
        _block.getWorld().playSound(_block.getLocation(), Sound.BLOCK_IRON_DOOR_OPEN, SoundCategory.BLOCKS, 1, 1);
        if (_player.getGameMode() != GameMode.CREATIVE)
        {
            _block.getWorld().playSound(_block.getLocation(), Sound.ITEM_SHIELD_BREAK, SoundCategory.BLOCKS, 1, 1);
            _key.subtract();
        }
    }
}
