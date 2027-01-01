package fr.byxis.fireland.trade.workshop;

import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.token.Purchase;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemGiver;
import fr.byxis.fireland.trade.InventoryItems;
import fr.byxis.fireland.trade.TokenPayment;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.permissions.PermissionAttachmentInfo;

/**
 * Make items from materials, take them when they are ready, and learn the recipes. The materials are taken on the main
 * thread, at the moment the item starts.
 */
public class Workshop
{
    /** The time that one token removes. */
    public static final Duration SPEED_UP = Duration.ofMinutes(10);
    /** The most items in progress, which is the size of the bench. */
    public static final int MOST_CRAFTS = 9;
    /** The tokens that one speed-up costs. */
    public static final int SPEED_UP_PRICE = 1;

    private static final String CRAFT_LIMIT = "fireland.workshop.craftlimit.";
    private static final String REDUCTION = "fireland.workshop.reduction.";
    private static final int MOST_REDUCTION = 100;

    private final Map<String, Recipe> m_recipes;
    private final ItemCatalog m_catalog;
    private final InventoryItems m_items;
    private final Workbenches m_benches;
    private final BreakRisk m_risk;
    private final InstantSource m_clock;
    private final TokenPayment m_tokens;
    private final EventPublisher m_events;

    /**
     * Create the workshop.
     *
     * @param _recipes the recipes, by item
     * @param _catalog the catalog that creates and recognizes the items
     * @param _benches the workbenches of the players
     * @param _risk    the chance that an item breaks
     * @param _clock   the current time
     * @param _tokens  the payment of the speed-ups
     * @param _events  where the crafted items and the learned recipes are announced
     */
    public Workshop(Map<String, Recipe> _recipes, ItemCatalog _catalog, Workbenches _benches, BreakRisk _risk,
            InstantSource _clock, TokenPayment _tokens, EventPublisher _events)
    {
        this.m_recipes = Map.copyOf(_recipes);
        this.m_catalog = _catalog;
        this.m_items = new InventoryItems(_catalog);
        this.m_benches = _benches;
        this.m_risk = _risk;
        this.m_clock = _clock;
        this.m_tokens = _tokens;
        this.m_events = _events;
    }

    /**
     * Find a recipe.
     *
     * @param _item the identifier of its item
     * @return the recipe, empty if there is none
     */
    public Optional<Recipe> find(String _item)
    {
        return Optional.ofNullable(m_recipes.get(_item));
    }

    /**
     * Get the recipes that a player can make: the known ones and the ones whose plan the player holds.
     *
     * @param _player the player
     * @return the recipes
     */
    public List<Recipe> recipesOf(Player _player)
    {
        Workbench bench = benchOf(_player);
        ItemStack[] slots = _player.getInventory().getStorageContents();
        return m_recipes.values().stream()
                .filter(recipe -> bench.progress(recipe.item()).isKnown() || m_items.count(slots, recipe.plan()) > 0)
                .toList();
    }

    /**
     * Get the workbench of a player.
     *
     * @param _player the player
     * @return the items in progress and the recipes, empty if the player is not connected
     */
    public Workbench benchOf(Player _player)
    {
        return m_benches.find(_player.getUniqueId()).orElse(Workbench.EMPTY);
    }

    /**
     * Count the materials of a recipe that a player has.
     *
     * @param _player the player
     * @param _recipe the recipe
     * @return how many of each material
     */
    public Map<String, Integer> materialsOf(Player _player, Recipe _recipe)
    {
        ItemStack[] slots = _player.getInventory().getStorageContents();
        Map<String, Integer> owned = new HashMap<>();
        _recipe.materials().keySet().forEach(material -> owned.put(material, m_items.count(slots, material)));
        return owned;
    }

    /**
     * Get how many items a player can make at once: the places of their rank, at least one, and the ones of their manuals.
     *
     * @param _player the player
     * @return the limit, at most {@value #MOST_CRAFTS}
     */
    public int limitOf(Player _player)
    {
        int rankSlots = Math.max(1, highest(_player, CRAFT_LIMIT));
        return Math.min(MOST_CRAFTS, rankSlots + benchOf(_player).manualSlots());
    }

    /**
     * Read the manual that a player holds. It is used up, unless they already read it.
     *
     * @param _player the player
     * @param _manual the manual
     * @param _hand   the hand that holds it
     * @return {@link CraftResult#MANUAL_READ} or {@link CraftResult#ALREADY_KNOWN}
     */
    public CraftResult read(Player _player, Manual _manual, EquipmentSlot _hand)
    {
        if (benchOf(_player).manuals().contains(_manual))
        {
            return CraftResult.ALREADY_KNOWN;
        }
        _player.getInventory().getItem(_hand).subtract();
        m_benches.update(_player.getUniqueId(), current -> current.read(_manual));
        return CraftResult.MANUAL_READ;
    }

    /**
     * Get how long an item takes for a player, with the bonus of their rank.
     *
     * @param _player the player
     * @param _recipe the recipe
     * @return the duration
     */
    public Duration durationFor(Player _player, Recipe _recipe)
    {
        return _recipe.durationWithBonus(Math.min(MOST_REDUCTION, highest(_player, REDUCTION)));
    }

    /**
     * Start an item. The materials are taken now.
     *
     * @param _player the player
     * @param _recipe the recipe
     * @return {@link CraftResult#STARTED}, or why it was refused
     */
    public CraftResult start(Player _player, Recipe _recipe)
    {
        Workbench bench = benchOf(_player);
        PlayerInventory inventory = _player.getInventory();
        ItemStack[] slots = inventory.getStorageContents();
        if (!bench.progress(_recipe.item()).isKnown() && m_items.count(slots, _recipe.plan()) == 0)
        {
            return CraftResult.UNKNOWN_RECIPE;
        }
        if (!bench.hasRoom(limitOf(_player)))
        {
            return CraftResult.NO_ROOM;
        }
        if (!_recipe.isPaidBy(materialsOf(_player, _recipe)))
        {
            return CraftResult.MISSING_MATERIALS;
        }
        _recipe.materials().forEach((material, amount) -> m_items.take(slots, material, amount));
        inventory.setStorageContents(slots);
        Instant now = m_clock.instant();
        Craft craft = Craft.start(_recipe, now, now.plus(durationFor(_player, _recipe)));
        m_benches.update(_player.getUniqueId(), current -> current.start(craft));
        return CraftResult.STARTED;
    }

    /**
     * Take an item that is ready. The chance to break is drawn now, and a broken item still counts for the learning.
     *
     * @param _player the player
     * @param _craft  the number of the item in progress
     * @return {@link CraftResult#TAKEN}, {@link CraftResult#BROKEN}, {@link CraftResult#REFUNDED} or why nothing happened
     */
    public CraftResult take(Player _player, UUID _craft)
    {
        Optional<Craft> ready = benchOf(_player).crafts().stream().filter(craft -> craft.id().equals(_craft)).findFirst();
        if (ready.isEmpty())
        {
            return CraftResult.NOT_READY;
        }
        Recipe recipe = m_recipes.get(ready.get().recipe());
        if (recipe == null)
        {
            return refund(_player, ready.get());
        }
        if (!ready.get().isReady(m_clock.instant()))
        {
            return CraftResult.NOT_READY;
        }
        Optional<ItemStack> item = m_catalog.create(recipe.item(), 1);
        if (item.isEmpty() || !ItemGiver.hasSpace(_player.getInventory(), List.of(item.get())))
        {
            return CraftResult.NO_SPACE;
        }
        boolean isBroken = m_risk.breaks(ready.get());
        if (!isBroken)
        {
            ItemGiver.give(_player.getInventory(), List.of(item.get()));
        }
        m_benches.update(_player.getUniqueId(), current -> current.finish(_craft));
        m_events.publish(new ItemCraftedEvent(_player, recipe.item(), isBroken));
        return isBroken ? CraftResult.BROKEN : CraftResult.TAKEN;
    }

    /**
     * Pay a token to remove time from an item and the risk that it breaks. Nothing changes until the token is taken.
     *
     * @param _player the player
     * @param _craft  the number of the item in progress
     * @param _onPaid what to do once the token is taken and the item changed, on the main thread
     * @return {@link CraftResult#SPED_UP} if the payment is asked, or {@link CraftResult#NOT_READY} if the item does not exist
     */
    public CraftResult speedUp(Player _player, UUID _craft, Runnable _onPaid)
    {
        Optional<Craft> craft = benchOf(_player).crafts().stream().filter(item -> item.id().equals(_craft)).findFirst();
        if (craft.isEmpty())
        {
            return CraftResult.NOT_READY;
        }
        m_tokens.charge(_player, Purchase.of(SPEED_UP_PRICE, Reason.WORKSHOP, craft.get().recipe()).savedWithWorld(),
                () ->
                {
                    m_benches.update(_player.getUniqueId(), current -> current.protect(_craft, SPEED_UP));
                    _onPaid.run();
                });
        return CraftResult.SPED_UP;
    }

    /**
     * Learn a recipe with its plan, once the player made enough items. One plan is used.
     *
     * @param _player the player
     * @param _recipe the recipe
     * @return {@link CraftResult#LEARNED}, or why it was refused
     */
    public CraftResult learn(Player _player, Recipe _recipe)
    {
        Workbench bench = benchOf(_player);
        if (bench.progress(_recipe.item()).isKnown())
        {
            return CraftResult.ALREADY_KNOWN;
        }
        PlayerInventory inventory = _player.getInventory();
        ItemStack[] slots = inventory.getStorageContents();
        if (!bench.canLearn(_recipe) || m_items.take(slots, _recipe.plan(), 1) == 0)
        {
            return CraftResult.NOT_YET_LEARNED;
        }
        inventory.setStorageContents(slots);
        m_benches.update(_player.getUniqueId(), current -> current.learn(_recipe.item()));
        m_events.publish(new RecipeLearnedEvent(_player, _recipe.item(), _recipe.category().experience()));
        return CraftResult.LEARNED;
    }

    /**
     * Teach a recipe to a player, without plan nor item made. For the staff.
     *
     * @param _player the player
     * @param _recipe the recipe
     */
    public void teach(Player _player, Recipe _recipe)
    {
        m_benches.update(_player.getUniqueId(), current -> current.learn(_recipe.item()));
    }

    /**
     * Make a player forget a recipe and the items made with it. For the staff.
     *
     * @param _player the player
     * @param _recipe the recipe
     */
    public void forget(Player _player, Recipe _recipe)
    {
        m_benches.update(_player.getUniqueId(), current -> current.forget(_recipe.item()));
    }

    /**
     * Get every recipe.
     *
     * @return the recipes, by item
     */
    public Map<String, Recipe> recipes()
    {
        return m_recipes;
    }

    private CraftResult refund(Player _player, Craft _craft)
    {
        List<ItemStack> materials = new ArrayList<>();
        _craft.materials().forEach((material, amount) -> m_catalog.create(material, amount).ifPresent(materials::add));
        if (!ItemGiver.give(_player.getInventory(), materials))
        {
            return CraftResult.NO_SPACE;
        }
        m_benches.update(_player.getUniqueId(), current -> current.cancel(_craft.id()));
        return CraftResult.REFUNDED;
    }

    private static int highest(Player _player, String _prefix)
    {
        return _player.getEffectivePermissions().stream()
                .filter(PermissionAttachmentInfo::getValue)
                .map(PermissionAttachmentInfo::getPermission)
                .filter(permission -> permission.startsWith(_prefix))
                .map(permission -> permission.substring(_prefix.length()))
                .filter(number -> number.matches("\\d{1,3}"))
                .mapToInt(Integer::parseInt)
                .max()
                .orElse(0);
    }
}
