package fr.byxis.fireland.survival.combat;

import java.util.List;
import java.util.stream.Stream;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Reduce the damage of the fire and of the Wither effect with the armor of a player.
 */
public class ArmorListener implements Listener
{
    private final DamageReduction m_fire;
    private final DamageReduction m_wither;

    /**
     * Create the listener.
     *
     * @param _fire   what protects from the fire
     * @param _wither what protects from the Wither effect
     */
    public ArmorListener(DamageReduction _fire, DamageReduction _wither)
    {
        this.m_fire = _fire;
        this.m_wither = _wither;
    }

    /**
     * Reduce a damage.
     *
     * @param _event the damage
     */
    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent _event)
    {
        if (!(_event.getEntity() instanceof Player player))
        {
            return;
        }
        switch (_event.getCause())
        {
            case FIRE, FIRE_TICK, LAVA, HOT_FLOOR, CAMPFIRE -> reduce(_event, player, m_fire);
            case WITHER -> reduce(_event, player, m_wither);
            default ->
            {
            }
        }
    }

    private static void reduce(EntityDamageEvent _event, Player _player, DamageReduction _reduction)
    {
        _event.setDamage(_reduction.apply(_event.getDamage(), wornBy(_player)));
    }

    private static List<String> wornBy(Player _player)
    {
        return Stream.of(_player.getInventory().getArmorContents())
                .filter(item -> item != null)
                .map(ItemStack::getType)
                .map(Enum::name)
                .toList();
    }
}
