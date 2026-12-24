package fr.byxis.fireland.world.ambience;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Let the players sit on the stairs. The seat is an invisible armor stand, which is never saved with the world.
 */
public class Seats implements Listener
{
    /** How often the empty seats are removed. */
    public static final long PERIOD_TICKS = 20;

    private static final double REACH = 1.5;
    private static final double DEPTH = 0.81;

    private final Set<Material> m_loots;
    private final Map<Block, ArmorStand> m_seats = new HashMap<>();

    /**
     * Create the seats.
     *
     * @param _loots the blocks that are opened as a container, where nobody can sit
     */
    public Seats(Set<Material> _loots)
    {
        this.m_loots = Set.copyOf(_loots);
    }

    /**
     * Sit on the clicked staircase, if it is free and near.
     *
     * @param _event the click
     */
    @EventHandler
    public void onClick(PlayerInteractEvent _event)
    {
        Block block = _event.getClickedBlock();
        if (_event.getAction() == Action.RIGHT_CLICK_BLOCK && _event.getHand() == EquipmentSlot.HAND
                && _event.getItem() == null && block != null && block.getBlockData() instanceof Stairs stairs
                && isFree(block, stairs))
        {
            sit(_event.getPlayer(), block, stairs);
        }
    }

    private boolean isFree(Block _block, Stairs _stairs)
    {
        return _stairs.getHalf() == Bisected.Half.BOTTOM && !m_loots.contains(_block.getType())
                && !m_seats.containsKey(_block) && !_block.getRelative(BlockFace.UP).getType().isCollidable();
    }

    private void sit(Player _player, Block _block, Stairs _stairs)
    {
        Location place = _block.getLocation().toCenterLocation().subtract(0, DEPTH, 0)
                .setDirection(_stairs.getFacing().getOppositeFace().getDirection());
        if (_player.isInsideVehicle() || _player.getLocation().distance(place) >= REACH)
        {
            return;
        }
        ArmorStand seat = _block.getWorld().spawn(place, ArmorStand.class, Seats::prepare);
        seat.addPassenger(_player);
        m_seats.put(_block, seat);
    }

    private static void prepare(ArmorStand _seat)
    {
        _seat.setPersistent(false);
        _seat.setVisible(false);
        _seat.setGravity(false);
        _seat.setSmall(true);
        _seat.setCollidable(false);
        _seat.setSilent(true);
        _seat.setInvulnerable(true);
    }

    /**
     * Remove the seats that nobody uses, and those whose staircase is gone. Run it on the main thread.
     */
    public void clean()
    {
        m_seats.entrySet().removeIf(entry ->
        {
            ArmorStand seat = entry.getValue();
            boolean isOver = seat.getPassengers().isEmpty() || !(entry.getKey().getBlockData() instanceof Stairs);
            if (isOver)
            {
                seat.remove();
            }
            return isOver;
        });
    }
}
