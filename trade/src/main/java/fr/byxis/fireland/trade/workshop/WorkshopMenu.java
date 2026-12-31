package fr.byxis.fireland.trade.workshop;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuModel;
import fr.byxis.fireland.core.menu.MenuPages;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.menu.MenuTile;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.trade.TradeMessage;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The menus of the workshop: the bench with the items in progress, and the list of the recipes that the player can make.
 */
public class WorkshopMenu
{
    /** The slots of the bench that show the items in progress. */
    public static final List<Integer> TRAYS = List.of(11, 13, 15);
    /** The slot of the button that opens the recipes. */
    public static final int RECIPES_SLOT = 0;
    /** The slot of the button that opens the recycler. */
    public static final int RECYCLING_SLOT = 8;
    /** The slot of the button that repairs the weapons, on the workbench under the trays. */
    public static final int REPAIR_SLOT = 22;
    /** The number of recipes on a page. */
    public static final int RECIPES_PER_PAGE = 45;

    private static final int BENCH_ROWS = 4;
    private static final int RECIPE_ROWS = 6;
    private static final long MINUTES_IN_HOUR = 60;
    private static final String ITEM = "item";
    private static final String TIME = "time";

    private final Workshop m_workshop;
    private final ItemCatalog m_catalog;
    private final InstantSource m_clock;
    private final Messages m_messages;
    private final MenuLayout m_layout;
    private final MenuPages m_pages;
    private final WeaponRepairs m_repairs;
    private final Consumer<Player> m_recycler;

    /**
     * Create the menus.
     *
     * @param _workshop the workshop
     * @param _catalog  the catalog that creates the icons
     * @param _clock    the current time
     * @param _messages the texts
     * @param _repairs  the repair of the weapons
     * @param _recycler opens the recycler for a player
     */
    public WorkshopMenu(Workshop _workshop, ItemCatalog _catalog, InstantSource _clock, Messages _messages,
            WeaponRepairs _repairs, Consumer<Player> _recycler)
    {
        this.m_workshop = _workshop;
        this.m_catalog = _catalog;
        this.m_clock = _clock;
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
        this.m_pages = new MenuPages(_messages, RECIPES_PER_PAGE);
        this.m_repairs = _repairs;
        this.m_recycler = _recycler;
    }

    /**
     * Open the bench.
     *
     * @param _player the player
     */
    public void open(Player _player)
    {
        Instant now = m_clock.instant();
        List<Craft> crafts = m_workshop.benchOf(_player).crafts();
        int limit = Workshop.limitOf(_player);
        List<MenuText> texts = new ArrayList<>();
        for (int index = 0; index < Math.min(crafts.size(), TRAYS.size()); index++)
        {
            if (crafts.get(index).isReady(now))
            {
                texts.add(MenuTile.READY.at(TRAYS.get(index)));
            }
        }
        Menu menu = new Menu(m_messages.text(_player, TradeMessage.WORKSHOP_TITLE), BENCH_ROWS,
                new MenuDrawing("workshop", m_messages.languageOf(_player), texts));
        for (int index = 0; index < TRAYS.size(); index++)
        {
            menu.set(TRAYS.get(index), tray(_player, crafts, index, limit, now));
        }
        menu.set(RECIPES_SLOT, new MenuButton(MenuIcon.of(Material.WRITABLE_BOOK,
                m_messages.text(_player, TradeMessage.WORKSHOP_RECIPES),
                m_messages.text(_player, TradeMessage.WORKSHOP_RECIPES_ABOUT)), click -> openRecipes(click.player(), 0)));
        menu.set(RECYCLING_SLOT, new MenuButton(MenuIcon.of(Material.GRINDSTONE,
                m_messages.text(_player, TradeMessage.WORKSHOP_RECYCLING),
                m_messages.text(_player, TradeMessage.WORKSHOP_RECYCLING_ABOUT)), click -> m_recycler.accept(click.player())));
        menu.set(REPAIR_SLOT, new MenuButton(MenuIcon.of(Material.ANVIL,
                m_messages.text(_player, TradeMessage.WORKSHOP_REPAIR),
                m_messages.text(_player, TradeMessage.WORKSHOP_REPAIR_ABOUT, number("price", WeaponRepairs.PRICE))),
                click -> clickRepair(click.player())));
        m_layout.apply(menu, _player);
        menu.open(_player);
    }

    /**
     * Open a page of the recipes that a player can make.
     *
     * @param _player the player
     * @param _page   the number of the page, from 0
     */
    public void openRecipes(Player _player, int _page)
    {
        List<Recipe> recipes = m_workshop.recipesOf(_player);
        Menu menu = new Menu(m_messages.text(_player, TradeMessage.RECIPES_TITLE), RECIPE_ROWS);
        List<Recipe> shown = m_pages.shown(recipes, _page);
        if (shown.isEmpty())
        {
            menu.set(Menu.ROW_SIZE * 2 + Menu.ROW_SIZE / 2, MenuButton.decoration(MenuIcon.of(Material.BARRIER,
                    m_messages.text(_player, TradeMessage.RECIPES_NONE))));
        }
        for (int index = 0; index < shown.size(); index++)
        {
            menu.set(index, recipe(_player, shown.get(index), _page));
        }
        m_layout.apply(menu, _player, click -> open(click.player()));
        m_pages.addArrows(menu, _player, _page, m_pages.hasNext(recipes.size(), _page), this::openRecipes);
        menu.open(_player);
    }

    /**
     * Write a duration for a player, rounded up to the minute.
     *
     * @param _duration the duration
     * @return the text, such as {@code 1 h 05} or {@code 12 min}
     */
    public static String timeText(Duration _duration)
    {
        long minutes = Math.max(0, Math.ceilDiv(_duration.toSeconds(), MINUTES_IN_HOUR));
        if (minutes < MINUTES_IN_HOUR)
        {
            return minutes + " min";
        }
        return String.format("%d h %02d", minutes / MINUTES_IN_HOUR, minutes % MINUTES_IN_HOUR);
    }

    private MenuButton tray(Player _player, List<Craft> _crafts, int _index, int _limit, Instant _now)
    {
        if (_index >= _crafts.size())
        {
            if (_index >= _limit)
            {
                return MenuButton.decoration(MenuIcon.of(Material.BARRIER,
                        m_messages.text(_player, TradeMessage.WORKSHOP_TRAY_LOCKED),
                        m_messages.text(_player, TradeMessage.WORKSHOP_TRAY_LOCKED_ABOUT)), MenuModel.LOCK);
            }
            return MenuButton.decoration(MenuIcon.of(Material.GRAY_STAINED_GLASS_PANE,
                    m_messages.text(_player, TradeMessage.WORKSHOP_TRAY_EMPTY)), MenuModel.EMPTY);
        }
        Craft craft = _crafts.get(_index);
        List<Component> lines = new ArrayList<>();
        if (craft.isReady(_now))
        {
            lines.add(m_messages.text(_player, TradeMessage.WORKSHOP_CRAFT_READY));
        }
        else
        {
            lines.add(m_messages.text(_player, TradeMessage.WORKSHOP_CRAFT_WAIT,
                    Placeholder.unparsed(TIME, timeText(Duration.between(_now, craft.readyAt())))));
            lines.add(m_messages.text(_player, TradeMessage.WORKSHOP_SPEED_UP,
                    number("minutes", Workshop.SPEED_UP.toMinutes()), number("price", Workshop.SPEED_UP_PRICE)));
        }
        if (craft.isProtected())
        {
            lines.add(m_messages.text(_player, TradeMessage.WORKSHOP_PROTECTED));
        }
        ItemStack icon = MenuIcon.withLines(iconOf(craft.recipe()), lines.toArray(Component[]::new));
        return new MenuButton(icon, click -> clickCraft(click, craft));
    }

    private MenuButton recipe(Player _player, Recipe _recipe, int _page)
    {
        Workbench bench = m_workshop.benchOf(_player);
        Map<String, Integer> owned = m_workshop.materialsOf(_player, _recipe);
        List<Component> lines = new ArrayList<>();
        _recipe.materials().forEach((material, needed) ->
        {
            int has = owned.getOrDefault(material, 0);
            lines.add(m_messages.text(_player, has >= needed ? TradeMessage.RECIPE_MATERIAL_OK
                    : TradeMessage.RECIPE_MATERIAL_MISSING, Placeholder.component("material", nameOf(material)),
                    number("owned", has), number("needed", needed)));
        });
        lines.add(m_messages.text(_player, TradeMessage.RECIPE_DURATION,
                Placeholder.unparsed(TIME, timeText(m_workshop.durationFor(_player, _recipe)))));
        RecipeProgress progress = bench.progress(_recipe.item());
        if (progress.isKnown())
        {
            lines.add(m_messages.text(_player, TradeMessage.RECIPE_KNOWN));
        }
        else
        {
            lines.add(m_messages.text(_player, TradeMessage.RECIPE_PROGRESS, number("made", progress.made()),
                    number("needed", _recipe.category().itemsToLearn())));
            lines.add(m_messages.text(_player, TradeMessage.RECIPE_CLICK_LEARN));
        }
        lines.add(m_messages.text(_player, TradeMessage.RECIPE_CLICK_START));
        ItemStack icon = MenuIcon.withLines(iconOf(_recipe.item()), lines.toArray(Component[]::new));
        return new MenuButton(icon, click -> clickRecipe(click, _recipe, _page));
    }

    private void clickCraft(MenuClick _click, Craft _craft)
    {
        Player player = _click.player();
        TagResolver item = Placeholder.component(ITEM, nameOf(_craft.recipe()));
        if (!_craft.isReady(m_clock.instant()))
        {
            if (m_workshop.speedUp(player, _craft.id(), () ->
            {
                m_messages.success(player, TradeMessage.WORKSHOP_SPED_UP, item,
                        number("minutes", Workshop.SPEED_UP.toMinutes()), number("price", Workshop.SPEED_UP_PRICE));
                open(player);
            }) == CraftResult.NOT_READY)
            {
                open(player);
            }
            return;
        }
        CraftResult result = m_workshop.take(player, _craft.id());
        switch (result)
        {
            case TAKEN -> m_messages.success(player, TradeMessage.CRAFT_TAKEN, item);
            case BROKEN -> m_messages.error(player, TradeMessage.CRAFT_BROKEN, item);
            case REFUNDED -> m_messages.info(player, TradeMessage.CRAFT_REFUNDED);
            case NO_SPACE -> m_messages.error(player, TradeMessage.CRAFT_NO_SPACE);
            default -> m_messages.error(player, TradeMessage.CRAFT_NOT_READY);
        }
        open(player);
    }

    private void clickRepair(Player _player)
    {
        TagResolver price = number("price", WeaponRepairs.PRICE);
        switch (m_repairs.repair(_player))
        {
            case REPAIRED -> m_messages.success(_player, TradeMessage.REPAIR_DONE, price);
            case NO_WEAPON -> m_messages.error(_player, TradeMessage.REPAIR_NO_WEAPON);
            case MISSING_SCRAP -> m_messages.error(_player, TradeMessage.REPAIR_MISSING_SCRAP, price);
            case UNAVAILABLE -> m_messages.error(_player, TradeMessage.REPAIR_UNAVAILABLE);
        }
    }

    private void clickRecipe(MenuClick _click, Recipe _recipe, int _page)
    {
        Player player = _click.player();
        TagResolver item = Placeholder.component(ITEM, nameOf(_recipe.item()));
        if (_click.type().isRightClick())
        {
            CraftResult result = m_workshop.learn(player, _recipe);
            switch (result)
            {
                case LEARNED -> m_messages.success(player, TradeMessage.RECIPE_LEARNED, item);
                case ALREADY_KNOWN -> m_messages.error(player, TradeMessage.RECIPE_ALREADY_KNOWN);
                default -> notYetLearned(player, _recipe, item);
            }
            openRecipes(player, _page);
            return;
        }
        CraftResult result = m_workshop.start(player, _recipe);
        switch (result)
        {
            case STARTED -> m_messages.success(player, TradeMessage.CRAFT_STARTED, item,
                    Placeholder.unparsed(TIME, timeText(m_workshop.durationFor(player, _recipe))));
            case NO_ROOM -> m_messages.error(player, TradeMessage.CRAFT_NO_ROOM);
            case MISSING_MATERIALS -> m_messages.error(player, TradeMessage.CRAFT_MISSING_MATERIALS);
            default -> m_messages.error(player, TradeMessage.CRAFT_UNKNOWN_RECIPE);
        }
        if (result == CraftResult.STARTED)
        {
            open(player);
            return;
        }
        openRecipes(player, _page);
    }

    private void notYetLearned(Player _player, Recipe _recipe, TagResolver _item)
    {
        Workbench bench = m_workshop.benchOf(_player);
        if (bench.canLearn(_recipe))
        {
            m_messages.error(_player, TradeMessage.RECIPE_PLAN_MISSING, _item);
            return;
        }
        int missing = _recipe.category().itemsToLearn() - bench.progress(_recipe.item()).made();
        m_messages.error(_player, TradeMessage.RECIPE_NOT_YET_LEARNED, _item, number("count", missing));
    }

    private ItemStack iconOf(String _item)
    {
        return m_catalog.create(_item, 1).orElseGet(() -> MenuIcon.of(Material.BARRIER, Component.text(_item)));
    }

    private Component nameOf(String _item)
    {
        return m_catalog.create(_item, 1).map(stack -> stack.getItemMeta().displayName()).orElse(Component.text(_item));
    }
}
