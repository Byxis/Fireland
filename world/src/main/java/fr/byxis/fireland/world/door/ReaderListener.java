package fr.byxis.fireland.world.door;

import fr.byxis.fireland.world.DoorSettings;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Opens the doors when the players use the readers, and closes those that a crash left open.
 */
public class ReaderListener implements Listener
{
    /** A player who keeps the button pressed clicks several times a second. */
    static final long PAUSE_TICKS = 20;

    private final Plugin m_plugin;
    private final DoorSettings m_settings;
    private final DoorAccess m_access;
    private final Doors m_doors;
    private final Set<UUID> m_paused = new HashSet<>();
    private final Set<Block> m_withoutDoor = new HashSet<>();

    /**
     * Create the listener.
     *
     * @param _plugin   the plugin that owns the pauses between two clicks
     * @param _settings the readers
     * @param _access   decides who can open a door
     * @param _doors    opens the doors
     */
    public ReaderListener(Plugin _plugin, DoorSettings _settings, DoorAccess _access, Doors _doors)
    {
        this.m_plugin = _plugin;
        this.m_settings = _settings;
        this.m_access = _access;
        this.m_doors = _doors;
    }

    /**
     * Open the door next to the clicked reader.
     *
     * @param _event the click
     */
    @EventHandler
    public void onClick(PlayerInteractEvent _event)
    {
        Block block = _event.getClickedBlock();
        if (_event.getAction() == Action.RIGHT_CLICK_BLOCK && _event.getHand() == EquipmentSlot.HAND && block != null)
        {
            Optional<Reader> reader = m_settings.readerAt(block);
            reader.ifPresent(found -> use(_event.getPlayer(), found, block, _event.getItem()));
        }
    }

    /**
     * Close the doors that a crash left open in a chunk.
     *
     * @param _event the loaded chunk
     */
    @EventHandler
    public void onChunkLoad(ChunkLoadEvent _event)
    {
        m_doors.closeForgotten(_event.getChunk());
    }

    private void use(Player _player, Reader _reader, Block _block, ItemStack _held)
    {
        if (isPaused(_player) || !m_access.isAccepted(_player, _reader, _held))
        {
            return;
        }
        IronDoor.near(_block).ifPresentOrElse(door -> m_doors.open(door, _reader.seconds(), _block),
                () -> reportWithoutDoor(_block));
    }

    private boolean isPaused(Player _player)
    {
        UUID id = _player.getUniqueId();
        if (!m_paused.add(id))
        {
            return true;
        }
        m_plugin.getServer().getScheduler().runTaskLater(m_plugin, () -> m_paused.remove(id), PAUSE_TICKS);
        return false;
    }

    private void reportWithoutDoor(Block _reader)
    {
        if (m_withoutDoor.add(_reader))
        {
            m_plugin.getLogger().log(Level.WARNING, "No iron door next to the reader in {0} at {1} {2} {3}",
                    new Object[] {_reader.getWorld().getName(), Integer.toString(_reader.getX()),
                            Integer.toString(_reader.getY()), Integer.toString(_reader.getZ())});
        }
    }
}
