package fr.byxis.fireland.survival.remedy;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.fireland.survival.effect.Mortals;
import java.util.Optional;
import java.util.function.Predicate;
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
 * Use the remedy held in the main hand. The game sends a second click after a click on a player, so a short cooldown makes
 * both count once.
 */
public class RemedyListener implements Listener
{
    private static final int COOLDOWN_TICKS = 20;
    private static final String SYRINGE_SOUND = "minecraft:gun.hud.seringue";

    private final ItemCatalog m_items;
    private final Remedies m_remedies;
    private final Predicate<Player> m_isKnown;
    private final Messages m_messages;

    /**
     * Create the listener.
     *
     * @param _items    recognizes the remedies
     * @param _remedies applies them
     * @param _isKnown  tells a real player from a character of another plugin
     * @param _messages the texts
     */
    public RemedyListener(ItemCatalog _items, Remedies _remedies, Predicate<Player> _isKnown, Messages _messages)
    {
        this.m_items = _items;
        this.m_remedies = _remedies;
        this.m_isKnown = _isKnown;
        this.m_messages = _messages;
    }

    /**
     * Use a remedy on oneself.
     *
     * @param _event the click
     */
    @EventHandler
    public void onUse(PlayerInteractEvent _event)
    {
        if (!_event.getAction().isRightClick() || _event.getHand() != EquipmentSlot.HAND)
        {
            return;
        }
        Player player = _event.getPlayer();
        findRemedy(player).ifPresent(remedy ->
        {
            _event.setUseItemInHand(Event.Result.DENY);
            use(remedy, player, player);
        });
    }

    /**
     * Use a remedy on a friend. A player whom this syringe would heal comes first, unless they sneak.
     *
     * @param _event the click
     */
    @EventHandler(ignoreCancelled = true)
    public void onUseOnFriend(PlayerInteractEntityEvent _event)
    {
        if (_event.getHand() != EquipmentSlot.HAND || !(_event.getRightClicked() instanceof Player friend)
                || !m_isKnown.test(friend))
        {
            return;
        }
        Player player = _event.getPlayer();
        findRemedy(player).ifPresent(remedy ->
                use(remedy, player, !player.isSneaking() && m_remedies.isHealing(remedy, player) ? player : friend));
    }

    private Optional<Remedy> findRemedy(Player _player)
    {
        return Mortals.canUseItems(_player)
                ? m_items.identify(_player.getInventory().getItemInMainHand()).flatMap(Remedy::of) : Optional.empty();
    }

    private void use(Remedy _remedy, Player _giver, Player _receiver)
    {
        ItemStack item = _giver.getInventory().getItemInMainHand();
        if (_giver.hasCooldown(item.getType()))
        {
            return;
        }
        _giver.setCooldown(item.getType(), COOLDOWN_TICKS);
        if (!m_remedies.isUseful(_remedy, _receiver))
        {
            m_messages.error(_giver, SurvivalMessage.REMEDY_USELESS);
            return;
        }
        if (_giver != _receiver)
        {
            m_messages.info(_giver, SurvivalMessage.REMEDY_GIVEN, Placeholder.component("remedy", item.displayName()),
                    Placeholder.unparsed("player", _receiver.getName()));
            m_messages.info(_receiver, SurvivalMessage.REMEDY_RECEIVED,
                    Placeholder.component("remedy", item.displayName()),
                    Placeholder.unparsed("player", _giver.getName()));
        }
        if (_giver.getGameMode() != GameMode.CREATIVE)
        {
            item.subtract();
        }
        _receiver.getWorld().playSound(_receiver.getLocation(), SYRINGE_SOUND, SoundCategory.PLAYERS, 1, 1);
        m_remedies.apply(_remedy, _receiver);
    }
}
