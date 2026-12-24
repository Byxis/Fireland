package fr.byxis.fireland.survival.equipment;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.survival.SurvivalMessage;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * The parachutes: one click opens it, it stays open until the player lands, and it wears out a little each time. Run
 * {@link #run} on the main thread, every quarter of a second.
 */
public class Parachutes implements Listener
{
    /** How often the open parachutes are checked. */
    static final long PERIOD_TICKS = 5;

    private static final String ID = "parachute";
    private static final Material CLOSED = Material.POPPY;
    private static final Material OPEN = Material.DANDELION;
    private static final String OPEN_SOUND = "minecraft:entity.bat.takeoff";
    private static final float OPEN_VOLUME = 0.1f;
    /** Longer than the period, so the fall never speeds up, and short enough to need no cleaning. */
    private static final int EFFECT_TICKS = 20;

    private final ItemCatalog m_items;
    private final double m_wear;
    private final int m_height;
    private final Predicate<Player> m_isForbidden;
    private final Messages m_messages;
    private final Set<UUID> m_open = new HashSet<>();

    /**
     * Create the parachutes.
     *
     * @param _items       recognizes them
     * @param _settings    their values
     * @param _isForbidden tells if a player is where no parachute opens
     * @param _messages    the texts
     */
    public Parachutes(ItemCatalog _items, EquipmentSettings _settings, Predicate<Player> _isForbidden, Messages _messages)
    {
        this.m_items = _items;
        this.m_wear = Durability.FULL / _settings.parachuteOpenings();
        this.m_height = _settings.parachuteHeight();
        this.m_isForbidden = _isForbidden;
        this.m_messages = _messages;
    }

    /**
     * Open a parachute.
     *
     * @param _event the click
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent _event)
    {
        ItemUse.of(_event, m_items, ID).filter(use -> !m_open.contains(use.player().getUniqueId()))
                .filter(use -> isFalling(use.player()))
                .ifPresent(this::open);
    }

    private void open(ItemUse _use)
    {
        Player player = _use.player();
        if (m_isForbidden.test(player))
        {
            m_messages.error(player, SurvivalMessage.PARACHUTE_FORBIDDEN);
            return;
        }
        ItemStack parachute = _use.item().withType(OPEN);
        if (Durability.of(parachute) <= 0)
        {
            _use.replace(ItemStack.empty());
            announceBreak(player);
            return;
        }
        Durability.lower(parachute, m_wear);
        _use.replace(parachute);
        m_open.add(player.getUniqueId());
        slow(player);
        player.getWorld().playSound(player.getLocation(), OPEN_SOUND, SoundCategory.PLAYERS, OPEN_VOLUME, 1);
    }

    /**
     * Close the parachute of a player who leaves, before their inventory is saved.
     *
     * @param _event the player who leaves
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent _event)
    {
        close(_event.getPlayer());
    }

    /**
     * Slow the players down again, and close the parachutes of those who landed.
     *
     * @param _players the connected players
     */
    void run(Collection<? extends Player> _players)
    {
        for (Player player : _players)
        {
            if (!m_open.contains(player.getUniqueId()))
            {
                continue;
            }
            if (hasLanded(player))
            {
                close(player);
            }
            else
            {
                slow(player);
            }
        }
    }

    /**
     * Close the parachute of a player, if it is open.
     *
     * @param _player the player
     */
    void close(Player _player)
    {
        if (!m_open.remove(_player.getUniqueId()))
        {
            return;
        }
        PlayerInventory inventory = _player.getInventory();
        for (int slot = 0; slot < inventory.getSize(); slot++)
        {
            ItemStack item = inventory.getItem(slot);
            if (item == null || item.getType() != OPEN || m_items.identify(item).filter(ID::equals).isEmpty())
            {
                continue;
            }
            if (Durability.of(item) <= 0)
            {
                inventory.setItem(slot, null);
                announceBreak(_player);
            }
            else
            {
                inventory.setItem(slot, item.withType(CLOSED));
            }
        }
    }

    private void announceBreak(Player _player)
    {
        _player.getWorld().playSound(_player.getLocation(), Sound.ENTITY_ITEM_BREAK, SoundCategory.PLAYERS, 1, 1);
        m_messages.info(_player, SurvivalMessage.PARACHUTE_BROKEN);
    }

    private static void slow(Player _player)
    {
        _player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, EFFECT_TICKS, 0, false, false));
    }

    private boolean isFalling(Player _player)
    {
        Location feet = _player.getLocation();
        for (int depth = 1; depth <= m_height; depth++)
        {
            if (!feet.clone().subtract(0, depth, 0).getBlock().isEmpty())
            {
                return false;
            }
        }
        return !hasLanded(_player);
    }

    private static boolean hasLanded(Player _player)
    {
        return _player.isOnGround() || _player.isInWater() || _player.isClimbing() || _player.isFlying()
                || _player.isGliding() || _player.isInsideVehicle() || _player.isDead();
    }
}
