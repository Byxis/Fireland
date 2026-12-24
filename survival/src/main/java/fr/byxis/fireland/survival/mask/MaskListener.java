package fr.byxis.fireland.survival.mask;

import fr.byxis.fireland.survival.effect.Mortals;
import fr.byxis.fireland.survival.equipment.Durability;
import fr.byxis.fireland.survival.infection.Infections;
import java.util.Optional;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffectType;

/**
 * Put a mask on with a right click, and stop the poison with it.
 */
public class MaskListener implements Listener
{
    private static final int COOLDOWN_TICKS = 20;
    private static final String MASK_SOUND = "minecraft:item.armor.equip_iron";
    private static final String GOGGLES_SOUND = "minecraft:gun.nvgoggle.on";

    private final Masks m_masks;
    private final Infections m_infections;

    /**
     * Create the listener.
     *
     * @param _masks      recognizes the masks
     * @param _infections tells who is infected, because a mask does not stop an infection
     */
    public MaskListener(Masks _masks, Infections _infections)
    {
        this.m_masks = _masks;
        this.m_infections = _infections;
    }

    /**
     * Exchange a mask held in any hand with the helmet. The same mask is refused, unless the worn one is worn out.
     *
     * @param _event the click
     */
    @EventHandler
    public void onPutOn(PlayerInteractEvent _event)
    {
        ItemStack held = _event.getItem();
        Optional<String> mask = m_masks.identify(held);
        if (!_event.getAction().isRightClick() || _event.getHand() == null || mask.isEmpty()
                || !Mortals.canUseItems(_event.getPlayer()))
        {
            return;
        }
        _event.setUseItemInHand(Event.Result.DENY);
        Player player = _event.getPlayer();
        ItemStack helmet = player.getInventory().getHelmet();
        if (player.hasCooldown(held.getType()) || m_masks.identify(helmet).equals(mask) && Durability.of(helmet) > 0)
        {
            return;
        }
        player.setCooldown(held.getType(), COOLDOWN_TICKS);
        player.getWorld().playSound(player.getLocation(), m_masks.isGoggles(held) ? GOGGLES_SOUND : MASK_SOUND,
                SoundCategory.PLAYERS, 1, 1);
        exchange(player, _event, held);
        m_masks.updateView(player);
    }

    private static void exchange(Player _player, PlayerInteractEvent _event, ItemStack _held)
    {
        PlayerInventory inventory = _player.getInventory();
        ItemStack helmet = inventory.getHelmet();
        inventory.setHelmet(_held.asOne());
        if (_held.getAmount() == 1)
        {
            inventory.setItem(_event.getHand(), helmet);
            return;
        }
        _held.subtract();
        if (helmet != null)
        {
            inventory.addItem(helmet).values()
                    .forEach(left -> _player.getWorld().dropItem(_player.getLocation(), left));
        }
    }

    /**
     * Stop the poison, except the one of an infection.
     *
     * @param _event the damage
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPoison(EntityDamageEvent _event)
    {
        if (_event.getCause() == EntityDamageEvent.DamageCause.POISON && _event.getEntity() instanceof Player player
                && m_masks.isFiltering(player) && !m_infections.isInfected(player.getUniqueId()))
        {
            _event.setCancelled(true);
            player.removePotionEffect(PotionEffectType.POISON);
            m_masks.wearOut(player);
        }
    }
}
