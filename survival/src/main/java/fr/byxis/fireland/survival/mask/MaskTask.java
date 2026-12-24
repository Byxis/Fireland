package fr.byxis.fireland.survival.mask;

import fr.byxis.fireland.survival.effect.Mortals;
import fr.byxis.fireland.survival.equipment.Durability;
import fr.byxis.fireland.survival.infection.Infections;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Give the night vision of the goggles, which last about 33 minutes. Clear the view of who wears a gas mask, and show its edge on
 * their screen. Run it on the main thread every two seconds.
 */
public class MaskTask
{
    /** How often the task runs. */
    public static final long PERIOD_TICKS = 40;

    private static final int VISION_TICKS = 300;
    private static final double GOGGLES_WEAR = 0.1;

    private final Masks m_masks;
    private final Infections m_infections;
    private final Set<UUID> m_seeing = new HashSet<>();

    /**
     * Create the task.
     *
     * @param _masks      recognizes the masks
     * @param _infections tells who is infected, because a mask does not stop an infection
     */
    public MaskTask(Masks _masks, Infections _infections)
    {
        this.m_masks = _masks;
        this.m_infections = _infections;
    }

    /**
     * Run once for every connected player.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        Set<UUID> seeing = new HashSet<>();
        for (Player player : _players)
        {
            if (Mortals.isMortal(player) && useGoggles(player))
            {
                seeing.add(player.getUniqueId());
            }
            else if (m_seeing.contains(player.getUniqueId()))
            {
                stopVision(player);
            }
            m_masks.updateView(player);
            if (m_masks.isFiltering(player) && !m_infections.isInfected(player.getUniqueId()))
            {
                player.removePotionEffect(PotionEffectType.BLINDNESS);
                player.removePotionEffect(PotionEffectType.NAUSEA);
            }
        }
        m_seeing.clear();
        m_seeing.addAll(seeing);
    }

    private boolean useGoggles(Player _player)
    {
        ItemStack helmet = _player.getInventory().getHelmet();
        if (!m_masks.isGoggles(helmet) || Durability.of(helmet) <= 0)
        {
            return false;
        }
        Durability.lower(helmet, GOGGLES_WEAR);
        _player.getInventory().setHelmet(helmet);
        _player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, VISION_TICKS, 0, false, false));
        return true;
    }

    private static void stopVision(Player _player)
    {
        PotionEffect vision = _player.getPotionEffect(PotionEffectType.NIGHT_VISION);
        if (vision != null && !vision.isInfinite() && vision.getDuration() <= VISION_TICKS)
        {
            _player.removePotionEffect(PotionEffectType.NIGHT_VISION);
        }
    }
}
