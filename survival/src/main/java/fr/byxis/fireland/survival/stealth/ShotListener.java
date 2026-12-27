package fr.byxis.fireland.survival.stealth;

import fr.byxis.fireland.common.event.Deed;
import fr.byxis.fireland.common.event.PlayerDeedEvent;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemCategory;
import java.util.List;
import me.deecaad.weaponmechanics.utils.CustomTag;
import me.deecaad.weaponmechanics.weapon.weaponevents.WeaponPostShootEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

/**
 * Listen to the shots of the firearms. This class needs the WeaponMechanics plugin.
 */
public class ShotListener implements Listener
{
    private final Noise m_noise;
    private final StealthRules m_rules;
    private final ItemCatalog m_items;

    /**
     * Create the listener.
     *
     * @param _noise brings the monsters
     * @param _rules the rules
     * @param _items recognizes the firearms
     */
    public ShotListener(Noise _noise, StealthRules _rules, ItemCatalog _items)
    {
        this.m_noise = _noise;
        this.m_rules = _rules;
        this.m_items = _items;
    }

    /**
     * Spread the noise of a shot by a player. WeaponMechanics also sends a shot when a grenade is thrown, which is silent.
     *
     * @param _event the shot, once even for a shotgun
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onShoot(WeaponPostShootEvent _event)
    {
        ItemStack weapon = _event.getWeaponStack();
        if (_event.getShooter() instanceof Player shooter && isFirearm(weapon))
        {
            List<String> attachments = attachmentsOf(weapon);
            m_noise.spread(shooter, m_rules.noise(_event.getWeaponTitle(), attachments));
            new PlayerDeedEvent(shooter, m_rules.isSilenced(_event.getWeaponTitle(), attachments)
                    ? Deed.FIRED_SILENCED_SHOT : Deed.FIRED_SHOT).callEvent();
        }
    }

    private boolean isFirearm(ItemStack _weapon)
    {
        return m_items.identify(_weapon).map(m_items::categoryOf).filter(ItemCategory.FIREARM::equals).isPresent();
    }

    private static List<String> attachmentsOf(ItemStack _weapon)
    {
        return CustomTag.ATTACHMENTS.hasStringArray(_weapon) ? List.of(CustomTag.ATTACHMENTS.getStringArray(_weapon)) : List.of();
    }
}
