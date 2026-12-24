package fr.byxis.fireland.survival.injury;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.fireland.survival.effect.Mortals;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.GameMode;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * Heal a leg with the morphine held in the main hand. The game sends a second click after a click on a player, so a short
 * cooldown makes both count once.
 */
public class MorphineListener implements Listener
{
    private static final String MORPHINE = "morphine_syringe";
    private static final int COOLDOWN_TICKS = 20;
    private static final String SYRINGE_SOUND = "minecraft:gun.hud.seringue";

    private final ItemCatalog m_items;
    private final Injuries m_injuries;
    private final Messages m_messages;

    /**
     * Create the listener.
     *
     * @param _items    recognizes the morphine
     * @param _injuries heals the legs
     * @param _messages the texts
     */
    public MorphineListener(ItemCatalog _items, Injuries _injuries, Messages _messages)
    {
        this.m_items = _items;
        this.m_injuries = _injuries;
        this.m_messages = _messages;
    }

    /**
     * Heal one's own leg.
     *
     * @param _event the click
     */
    @EventHandler
    public void onUse(PlayerInteractEvent _event)
    {
        Player player = _event.getPlayer();
        if (_event.getAction().isRightClick() && _event.getHand() == EquipmentSlot.HAND && isHoldingMorphine(player))
        {
            _event.setUseItemInHand(Event.Result.DENY);
            use(player, player);
        }
    }

    /**
     * Heal the leg of a friend. A healer with a broken leg comes first, unless they sneak.
     *
     * @param _event the click
     */
    @EventHandler(ignoreCancelled = true)
    public void onUseOnFriend(PlayerInteractEntityEvent _event)
    {
        Player player = _event.getPlayer();
        if (_event.getHand() == EquipmentSlot.HAND && _event.getRightClicked() instanceof Player friend
                && m_injuries.isKnown(friend.getUniqueId()) && isHoldingMorphine(player))
        {
            boolean isHealerFirst = !player.isSneaking() && m_injuries.isLegBroken(player.getUniqueId());
            use(player, isHealerFirst ? player : friend);
        }
    }

    private boolean isHoldingMorphine(Player _player)
    {
        return Mortals.canUseItems(_player)
                && m_items.identify(_player.getInventory().getItemInMainHand()).filter(MORPHINE::equals).isPresent();
    }

    private void use(Player _healer, Player _injured)
    {
        ItemStack morphine = _healer.getInventory().getItemInMainHand();
        if (_healer.hasCooldown(morphine.getType()))
        {
            return;
        }
        _healer.setCooldown(morphine.getType(), COOLDOWN_TICKS);
        if (!m_injuries.isLegBroken(_injured.getUniqueId()))
        {
            m_messages.error(_healer, SurvivalMessage.LEG_NOT_BROKEN);
            return;
        }
        if (_healer.getGameMode() != GameMode.CREATIVE)
        {
            morphine.subtract();
        }
        m_injuries.heal(_injured);
        _injured.getWorld().playSound(_injured.getLocation(), SYRINGE_SOUND, SoundCategory.PLAYERS, 1, 1);
        announce(_healer, _injured);
    }

    private void announce(Player _healer, Player _injured)
    {
        if (_healer.equals(_injured))
        {
            m_messages.success(_injured, SurvivalMessage.LEG_HEALED);
            return;
        }
        m_messages.success(_healer, SurvivalMessage.FRIEND_HEALED, Placeholder.unparsed("player", _injured.getName()));
        m_messages.success(_injured, SurvivalMessage.HEALED_BY_FRIEND, Placeholder.unparsed("player", _healer.getName()));
    }
}
