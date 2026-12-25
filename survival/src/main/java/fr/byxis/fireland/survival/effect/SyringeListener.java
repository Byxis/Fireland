package fr.byxis.fireland.survival.effect;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.ItemCatalog;
import java.util.Optional;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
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
 * Use the syringe held in the main hand, on oneself or on a friend. The game sends a second click after a click on a
 * player, so a short cooldown makes both count once.
 *
 * @param <T> what the syringe contains
 */
public abstract class SyringeListener<T> implements Listener
{
    private static final int COOLDOWN_TICKS = 20;
    private static final String SOUND = "minecraft:gun.hud.seringue";

    private final ItemCatalog m_items;
    private final Predicate<Player> m_isKnown;
    private final Messages m_messages;

    /**
     * Create the listener.
     *
     * @param _items    recognizes the syringes
     * @param _isKnown  tells a real player from a character of another plugin
     * @param _messages the texts
     */
    protected SyringeListener(ItemCatalog _items, Predicate<Player> _isKnown, Messages _messages)
    {
        this.m_items = _items;
        this.m_isKnown = _isKnown;
        this.m_messages = _messages;
    }

    /**
     * Use a syringe on oneself.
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
        findHeld(player).ifPresent(content ->
        {
            _event.setUseItemInHand(Event.Result.DENY);
            use(content, player, player);
        });
    }

    /**
     * Use a syringe on a friend. A player whom it would heal comes first, unless they sneak.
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
        findHeld(player).ifPresent(content ->
                use(content, player, !player.isSneaking() && isHealing(content, player) ? player : friend));
    }

    private Optional<T> findHeld(Player _player)
    {
        return Mortals.canUseItems(_player)
                ? m_items.identify(_player.getInventory().getItemInMainHand()).flatMap(this::find) : Optional.empty();
    }

    private void use(T _content, Player _giver, Player _receiver)
    {
        ItemStack syringe = _giver.getInventory().getItemInMainHand();
        if (_giver.hasCooldown(syringe.getType()))
        {
            return;
        }
        _giver.setCooldown(syringe.getType(), COOLDOWN_TICKS);
        if (!isUseful(_content, _receiver))
        {
            m_messages.error(_giver, uselessMessage());
            return;
        }
        Component name = syringe.displayName();
        if (_giver.getGameMode() != GameMode.CREATIVE)
        {
            syringe.subtract();
        }
        _receiver.getWorld().playSound(_receiver.getLocation(), SOUND, SoundCategory.PLAYERS, 1, 1);
        announce(name, _giver, _receiver);
        apply(_content, _receiver);
    }

    /**
     * Find what a syringe contains.
     *
     * @param _item the identifier of the item
     * @return the content, or empty for an item that this listener leaves alone
     */
    protected abstract Optional<T> find(String _item);

    /**
     * Tell if a syringe heals a player who holds it, so they come before their friend.
     *
     * @param _content what the syringe contains
     * @param _player  the player
     * @return whether they need it
     */
    protected abstract boolean isHealing(T _content, Player _player);

    /**
     * Tell if a syringe does something to a player, so that a useless one is not lost.
     *
     * @param _content  what the syringe contains
     * @param _receiver the player who would receive it
     * @return whether to use it
     */
    protected abstract boolean isUseful(T _content, Player _receiver);

    /**
     * Get what the giver reads when the syringe is not useful.
     *
     * @return the text
     */
    protected abstract MessageKey uselessMessage();

    /**
     * Tell the players that the syringe is used. The giver and the receiver are the same player when it is not for a friend.
     *
     * @param _syringe  the name of the item
     * @param _giver    who holds the syringe
     * @param _receiver who receives it
     */
    protected abstract void announce(Component _syringe, Player _giver, Player _receiver);

    /**
     * Do what the syringe does. Its item is already taken.
     *
     * @param _content  what the syringe contains
     * @param _receiver the player who receives it
     */
    protected abstract void apply(T _content, Player _receiver);
}
