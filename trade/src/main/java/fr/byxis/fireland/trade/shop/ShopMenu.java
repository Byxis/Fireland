package fr.byxis.fireland.trade.shop;

import static fr.byxis.fireland.common.message.Placeholders.money;
import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuCard;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuFont;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuPages;
import fr.byxis.fireland.core.menu.MenuSign;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.menu.MenuTile;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.trade.TradeMessage;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

/**
 * The menu of a shop: ten articles a page, each with its prices on a label under it. A left click buys, a right click sells
 * one item back, and with the shift key up to {@value Shops#MOST_SOLD}. The shops of the cosmetic merchant have a tab each
 * on the first row.
 */
public class ShopMenu
{
    /** The number of articles on a page. */
    public static final int PER_PAGE = 10;

    private static final int ROWS = 6;
    private static final int[] COLUMNS = {0, 2, 4, 6, 8};
    private static final int FIRST_ROW = 1;
    private static final int ROWS_BETWEEN = 2;
    private static final int CENTER_X = 16;
    private static final int SLOT_WIDTH = 18;
    private static final int LABEL_Y = 55;
    private static final int ROW_HEIGHT = 36;
    private static final int BUY_Y = 2;
    private static final int SELL_Y = 9;
    private static final int TOKEN_Y = 4;
    private static final int CHECK_HALF_WIDTH = 3;
    private static final int TAB_WIDTH = 3;
    private static final String STALL = "shop";
    private static final String SHOWCASE = "shop_tokens";
    private static final TextColor BUY_COLOR = TextColor.color(0x2F6B26);
    private static final TextColor SELL_COLOR = TextColor.color(0xA3281F);
    private static final TextColor TOKEN_COLOR = TextColor.color(0x55FFFF);
    private static final TextColor SHOWCASE_MONEY_COLOR = TextColor.color(0x7ED957);
    private static final TextColor OWNED_COLOR = TextColor.color(0xB8F59F);

    private final Shops m_shops;
    private final Messages m_messages;
    private final MenuLayout m_layout;
    private final MenuPages m_pages;

    /**
     * Create the menu.
     *
     * @param _shops    the shops
     * @param _messages the texts
     */
    public ShopMenu(Shops _shops, Messages _messages)
    {
        this.m_shops = _shops;
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
        this.m_pages = new MenuPages(_messages, PER_PAGE);
    }

    /**
     * Open the first page of a shop, if the player has its level.
     *
     * @param _player the player
     * @param _shop   the shop
     */
    public void open(Player _player, Shop _shop)
    {
        if (!m_shops.canUse(_player, _shop))
        {
            m_messages.error(_player, TradeMessage.SHOP_LOCKED);
            return;
        }
        open(_player, _shop, 0);
    }

    /**
     * Get the slot of an article of a page.
     *
     * @param _index the place of the article on its page, from 0
     * @return the slot of its item, from 0
     */
    public static int slotOf(int _index)
    {
        int row = FIRST_ROW + ROWS_BETWEEN * (_index / COLUMNS.length);
        return row * Menu.ROW_SIZE + COLUMNS[_index % COLUMNS.length];
    }

    private void open(Player _player, Shop _shop, int _page)
    {
        List<Article> all = m_shops.visibleArticles(_shop);
        List<Article> shown = m_pages.shown(all, _page);
        boolean isShowcase = all.stream().allMatch(PermissionArticle.class::isInstance);
        List<MenuText> texts = new ArrayList<>();
        for (int index = 0; index < shown.size(); index++)
        {
            texts.addAll(prices(_player, _shop, shown.get(index), index, isShowcase));
        }
        Optional<CosmeticTab> tab = CosmeticTab.of(_shop.name());
        Component title = tab.map(found -> m_messages.text(_player, TradeMessage.COSMETICS_TITLE))
                .orElseGet(() -> m_messages.text(_player, TradeMessage.SHOP_TITLE,
                        Placeholder.unparsed("shop", _shop.titleIn(m_messages.languageOf(_player)))));
        String drawing = tab.map(CosmeticTab::drawing).orElse(isShowcase ? SHOWCASE : STALL);
        Menu menu = new Menu(title, ROWS, new MenuDrawing(drawing, m_messages.languageOf(_player), texts));
        tab.ifPresent(open -> addTabs(menu, _player, open));
        for (int index = 0; index < shown.size(); index++)
        {
            int slot = slotOf(index);
            menu.set(slot, new MenuCard(slot, 1, ROWS_BETWEEN, slot, true), button(_player, _shop, shown.get(index), _page));
        }
        m_layout.apply(menu, _player);
        m_pages.addArrows(menu, _player, _page, m_pages.hasNext(all.size(), _page),
                (player, page) -> open(player, _shop, page));
        menu.open(_player);
    }

    private void addTabs(Menu _menu, Player _player, CosmeticTab _open)
    {
        for (CosmeticTab tab : CosmeticTab.values())
        {
            int first = tab.ordinal() * TAB_WIDTH;
            int middle = first + TAB_WIDTH / 2;
            ItemStack icon = MenuIcon.of(tab.icon(), m_messages.text(_player, tab.label()),
                    m_messages.text(_player, tab == _open ? TradeMessage.COSMETICS_TAB_HERE
                            : TradeMessage.COSMETICS_TAB_SEE));
            _menu.set(middle, new MenuCard(first, TAB_WIDTH, 1, middle), new MenuButton(icon, click ->
            {
                if (tab != _open)
                {
                    m_shops.find(tab.shop()).ifPresent(shop -> open(click.player(), shop));
                }
            }));
        }
    }

    private List<MenuText> prices(Player _player, Shop _shop, Article _article, int _index, boolean _isShowcase)
    {
        int centerX = CENTER_X + SLOT_WIDTH * COLUMNS[_index % COLUMNS.length];
        int labelY = LABEL_Y + ROW_HEIGHT * (_index / COLUMNS.length);
        if (_article instanceof ItemArticle item)
        {
            Quote quote = m_shops.quote(_player, _shop, item);
            List<MenuText> texts = new ArrayList<>();
            texts.add(MenuText.centered(MenuFont.DIGITS, centerX, labelY + BUY_Y, whole(quote.buy()) + "$", BUY_COLOR));
            if (quote.sell().signum() > 0)
            {
                texts.add(MenuText.centered(MenuFont.DIGITS, centerX, labelY + SELL_Y, whole(quote.sell()) + "$", SELL_COLOR));
            }
            return texts;
        }
        PermissionArticle permission = (PermissionArticle) _article;
        if (m_shops.owns(_player, permission))
        {
            return List.of(MenuTile.ACTIVE.at(slotOf(_index) + Menu.ROW_SIZE),
                    MenuSign.CHECK.at(centerX - CHECK_HALF_WIDTH, labelY + TOKEN_Y, OWNED_COLOR));
        }
        String price = whole(m_shops.priceFor(_player, _shop, permission));
        if (permission.currency() == Currency.MONEY)
        {
            TextColor color = _isShowcase ? SHOWCASE_MONEY_COLOR : BUY_COLOR;
            return List.of(MenuText.centered(MenuFont.DIGITS, centerX, labelY + TOKEN_Y, price + "$", color));
        }
        int width = MenuFont.TEXT.widthOf(price + "⛁");
        return new MenuText(MenuFont.TEXT, centerX - (width - 1) / 2, labelY + TOKEN_Y, price, TOKEN_COLOR).withToken();
    }

    private MenuButton button(Player _player, Shop _shop, Article _article, int _page)
    {
        if (_article instanceof ItemArticle item)
        {
            Quote quote = m_shops.quote(_player, _shop, item);
            List<Component> lines = new ArrayList<>();
            lines.add(m_messages.text(_player, TradeMessage.SHOP_BUY_PRICE, money("price", quote.buy())));
            if (quote.sell().signum() > 0)
            {
                lines.add(m_messages.text(_player, TradeMessage.SHOP_SELL_PRICE, money("price", quote.sell())));
            }
            lines.add(m_messages.text(_player, TradeMessage.SHOP_CLICK_BUY));
            if (quote.sell().signum() > 0)
            {
                lines.add(m_messages.text(_player, TradeMessage.SHOP_CLICK_SELL, number("most", Shops.MOST_SOLD)));
            }
            ItemStack icon = m_shops.iconOf(item)
                    .map(stack -> MenuIcon.withLines(stack, lines.toArray(Component[]::new)))
                    .orElseGet(() -> MenuIcon.of(Material.BARRIER, Component.text(item.item()),
                            lines.toArray(Component[]::new)));
            return new MenuButton(icon, click -> clickItem(click, _shop, item, quote.buy(), _page));
        }
        PermissionArticle permission = (PermissionArticle) _article;
        Component line = m_shops.owns(_player, permission) ? m_messages.text(_player, TradeMessage.SHOP_OWNED_LINE)
                : priceLine(_player, _shop, permission);
        ItemStack icon = MenuIcon.of(permission.icon(), MiniMessage.miniMessage().deserialize(permission.name()), line);
        if (permission.model() != 0)
        {
            icon.editMeta(meta -> meta.setCustomModelData(permission.model()));
        }
        return new MenuButton(icon, click -> clickPermission(click, _shop, permission, _page));
    }

    private Component priceLine(Player _player, Shop _shop, PermissionArticle _article)
    {
        BigDecimal price = m_shops.priceFor(_player, _shop, _article);
        return _article.currency() == Currency.TOKENS
                ? m_messages.text(_player, TradeMessage.SHOP_TOKEN_PRICE, money("price", price))
                : m_messages.text(_player, TradeMessage.SHOP_BUY_PRICE, money("price", price));
    }

    private void clickItem(MenuClick _click, Shop _shop, ItemArticle _article, BigDecimal _shown, int _page)
    {
        Player player = _click.player();
        Component name = m_shops.iconOf(_article).map(stack -> stack.getItemMeta().displayName())
                .orElse(Component.text(_article.item()));
        if (_click.type().isLeftClick())
        {
            BigDecimal price = m_shops.quote(player, _shop, _article).buy();
            PurchaseResult result = m_shops.buy(player, _shop, _article, _shown);
            if (result == PurchaseResult.BOUGHT)
            {
                m_messages.success(player, TradeMessage.SHOP_BOUGHT, Placeholder.component("item", name),
                        money("price", price));
            }
            refuse(player, _shop, result, _page);
            return;
        }
        if (_click.type().isRightClick())
        {
            Sale sale = m_shops.sell(player, _shop, _article, _click.type() == ClickType.SHIFT_RIGHT);
            if (sale.count() == 0)
            {
                m_messages.error(player, TradeMessage.SHOP_NOTHING_TO_SELL);
                return;
            }
            m_messages.success(player, TradeMessage.SHOP_SOLD, Placeholder.component("item", name),
                    number("count", sale.count()), money("price", sale.paid()));
        }
    }

    private void clickPermission(MenuClick _click, Shop _shop, PermissionArticle _article, int _page)
    {
        Player player = _click.player();
        m_shops.buy(player, _shop, _article, result ->
        {
            if (result == PurchaseResult.BOUGHT)
            {
                m_messages.success(player, TradeMessage.SHOP_BOUGHT_PERMISSION,
                        Placeholder.component("item", MiniMessage.miniMessage().deserialize(_article.name())));
                open(player, _shop, _page);
                return;
            }
            refuse(player, _shop, result, _page);
        });
    }

    private void refuse(Player _player, Shop _shop, PurchaseResult _result, int _page)
    {
        switch (_result)
        {
            case BOUGHT ->
            {
            }
            case LOCKED -> m_messages.error(_player, TradeMessage.SHOP_LOCKED);
            case OWNED -> m_messages.error(_player, TradeMessage.SHOP_OWNED);
            case NO_SPACE -> m_messages.error(_player, TradeMessage.SHOP_NO_SPACE);
            case NOT_ENOUGH_MONEY -> m_messages.error(_player, TradeMessage.SHOP_NOT_ENOUGH);
            case UNAVAILABLE ->
            {
                m_messages.error(_player, TradeMessage.SHOP_NO_LONGER_SOLD);
                open(_player, _shop, _page);
            }
            case PRICE_CHANGED ->
            {
                m_messages.error(_player, TradeMessage.SHOP_PRICE_CHANGED);
                open(_player, _shop, _page);
            }
        }
    }

    private static String whole(BigDecimal _price)
    {
        return _price.stripTrailingZeros().toPlainString();
    }
}
