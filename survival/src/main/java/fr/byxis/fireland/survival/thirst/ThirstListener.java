package fr.byxis.fireland.survival.thirst;

import fr.byxis.fireland.common.event.Deed;
import fr.byxis.fireland.common.event.PlayerDeedEvent;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.fireland.survival.SurvivalPermission;
import fr.byxis.fireland.survival.effect.BodyEffect;
import fr.byxis.fireland.survival.effect.Mortals;
import fr.byxis.fireland.survival.infection.InfectionKind;
import fr.byxis.fireland.survival.infection.Infections;
import java.time.InstantSource;
import java.util.Optional;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.block.Block;
import org.bukkit.block.data.Levelled;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.CauldronLevelChangeEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Apply the thirst in the game: the bottles that are filled and drunk, the health, and the respawn.
 */
public class ThirstListener implements Listener
{
    private static final int REACH = 5;
    private static final int FILL_COOLDOWN_TICKS = 20;
    private static final int TICKS_PER_SECOND = 20;
    private static final int DIRTY_WATER_SECONDS = 60;
    private static final int WITHER_SECONDS = 20;

    private final SessionStore<Thirst> m_store;
    private final ThirstRules m_rules;
    private final Infections m_infections;
    private final Messages m_messages;
    private final InstantSource m_clock;

    /**
     * Create the listener.
     *
     * @param _store         the thirst of the connected players
     * @param _rules         the rules
     * @param _infections    infects a player who drank dirty water
     * @param _messages      the texts
     * @param _clock         the current time
     */
    public ThirstListener(SessionStore<Thirst> _store, ThirstRules _rules, Infections _infections,
                          Messages _messages, InstantSource _clock)
    {
        this.m_store = _store;
        this.m_rules = _rules;
        this.m_infections = _infections;
        this.m_messages = _messages;
        this.m_clock = _clock;
    }

    /**
     * Give back some thirst for a bottle of water, and the effects of dirty water.
     *
     * @param _event the drink
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDrink(PlayerItemConsumeEvent _event)
    {
        if (!WaterBottles.isWater(_event.getItem()))
        {
            return;
        }
        Player player = _event.getPlayer();
        boolean isClean = WaterBottles.isClean(_event.getItem());
        Optional<Thirst> thirst = m_store.find(player.getUniqueId());
        if (thirst.isEmpty())
        {
            return;
        }
        if (!m_rules.isThirsty(m_store.update(player.getUniqueId(), current -> m_rules.drink(current, isClean))))
        {
            BodyEffect.THIRST.display(player, false);
        }
        new PlayerDeedEvent(player, isClean ? Deed.DRANK_CLEAN_WATER : Deed.DRANK_DIRTY_WATER).callEvent();
        if (!isClean)
        {
            sicken(player);
        }
    }

    private void sicken(Player _player)
    {
        _player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, DIRTY_WATER_SECONDS * TICKS_PER_SECOND, 0));
        _player.addPotionEffect(new PotionEffect(PotionEffectType.HUNGER, DIRTY_WATER_SECONDS * TICKS_PER_SECOND, 1));
        ThirstRules.DirtyWater effects = m_rules.throwDirtyWater();
        if (effects.isWithered())
        {
            _player.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, WITHER_SECONDS * TICKS_PER_SECOND, 1));
        }
        if (effects.isInfected())
        {
            m_infections.contaminate(_player, InfectionKind.PRIMARY);
        }
    }

    /**
     * Stop the health from coming back when the player is too thirsty.
     *
     * @param _event the health that comes back
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onRegainHealth(EntityRegainHealthEvent _event)
    {
        if (_event.getRegainReason() == EntityRegainHealthEvent.RegainReason.SATIATED
                && _event.getEntity() instanceof Player player
                && m_store.find(player.getUniqueId()).filter(m_rules::isThirsty).isPresent())
        {
            _event.setCancelled(true);
        }
    }

    /**
     * Fill the gauge after a death.
     *
     * @param _event the respawn
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent _event)
    {
        Player player = _event.getPlayer();
        if (m_store.find(player.getUniqueId()).isPresent())
        {
            m_store.update(player.getUniqueId(), thirst -> thirst.withLevel(Thirst.MAXIMUM));
        }
    }

    /**
     * A cauldron never empties when a player fills a bottle.
     *
     * @param _event the change of the cauldron
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCauldronChange(CauldronLevelChangeEvent _event)
    {
        if (_event.getEntity() instanceof Player player && isHoldingBottle(player))
        {
            _event.setCancelled(true);
        }
    }

    /**
     * Fill a bottle: clean from a full cauldron, dirty from any other water, unless the player can purify it.
     *
     * @param _event the click
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onFill(PlayerInteractEvent _event)
    {
        Player player = _event.getPlayer();
        EquipmentSlot hand = _event.getHand();
        if (hand == null || !Mortals.canUseItems(player)
                || player.getInventory().getItem(hand).getType() != Material.GLASS_BOTTLE
                || player.hasCooldown(Material.GLASS_BOTTLE))
        {
            return;
        }
        Optional<Boolean> isClean = findWater(_event, player);
        if (isClean.isEmpty())
        {
            return;
        }
        _event.setCancelled(true);
        player.setCooldown(Material.GLASS_BOTTLE, FILL_COOLDOWN_TICKS);
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_BOTTLE_FILL, SoundCategory.PLAYERS, 1, 1);
        boolean clean = isClean.get() || purify(player);
        ItemStack empty = player.getInventory().getItem(hand);
        empty.setAmount(empty.getAmount() - 1);
        player.getInventory().addItem(WaterBottles.create(clean)).values()
                .forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
    }

    private static Optional<Boolean> findWater(PlayerInteractEvent _event, Player _player)
    {
        Block clicked = _event.getClickedBlock();
        if (_event.getAction() == Action.RIGHT_CLICK_BLOCK && clicked != null)
        {
            if (clicked.getType() == Material.WATER_CAULDRON)
            {
                return isFull(clicked) ? Optional.of(true) : Optional.empty();
            }
            if (isWater(clicked) || isWater(clicked.getRelative(0, 1, 0)))
            {
                return Optional.of(false);
            }
        }
        if (_event.getAction() == Action.RIGHT_CLICK_BLOCK || _event.getAction() == Action.RIGHT_CLICK_AIR)
        {
            return isWater(_player.getTargetBlockExact(REACH, FluidCollisionMode.SOURCE_ONLY))
                    ? Optional.of(false) : Optional.empty();
        }
        return Optional.empty();
    }

    private static boolean isFull(Block _cauldron)
    {
        return _cauldron.getBlockData() instanceof Levelled level && level.getLevel() == level.getMaximumLevel();
    }

    private static boolean isWater(Block _block)
    {
        return _block != null && (_block.getType() == Material.WATER
                || _block.getBlockData() instanceof Waterlogged waterlogged && waterlogged.isWaterlogged());
    }

    private boolean purify(Player _player)
    {
        Optional<Thirst> purified = m_store.find(_player.getUniqueId())
                .flatMap(thirst -> m_rules.purify(thirst, purificationLevel(_player), m_clock.instant()));
        if (purified.isEmpty())
        {
            return false;
        }
        m_store.update(_player.getUniqueId(), thirst -> thirst.withNextPurification(purified.get().nextPurification()));
        m_messages.info(_player, SurvivalMessage.PURIFIED);
        return true;
    }

    private static int purificationLevel(Player _player)
    {
        if (SurvivalPermission.PURIFY_3.isGivenTo(_player))
        {
            return 3;
        }
        if (SurvivalPermission.PURIFY_2.isGivenTo(_player))
        {
            return 2;
        }
        return SurvivalPermission.PURIFY_1.isGivenTo(_player) ? 1 : 0;
    }

    private static boolean isHoldingBottle(Player _player)
    {
        return _player.getInventory().getItemInMainHand().getType() == Material.GLASS_BOTTLE
                || _player.getInventory().getItemInOffHand().getType() == Material.GLASS_BOTTLE;
    }
}
