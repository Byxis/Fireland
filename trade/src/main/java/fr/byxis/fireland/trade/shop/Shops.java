package fr.byxis.fireland.trade.shop;

import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.token.Purchase;
import fr.byxis.fireland.economy.wallet.Wallet;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemGiver;
import fr.byxis.fireland.trade.InventoryItems;
import fr.byxis.fireland.trade.TradePermission;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/**
 * Buy and sell in the shops. A refusal never changes the money or the inventory.
 */
public class Shops
{
    /** The most items sold back at once. */
    public static final int MOST_SOLD = 64;

    private final Map<String, Shop> m_shops;
    private final ItemCatalog m_catalog;
    private final InventoryItems m_items;
    private final Wallet m_wallet;
    private final Customers m_customers;
    private final Grants m_grants;
    private final EventPublisher m_events;
    private Set<String> m_onSale = Set.of();

    /**
     * Create the service.
     *
     * @param _shops     the shops, by name
     * @param _catalog   the catalog that creates and recognizes the items
     * @param _wallet    the pocket money
     * @param _customers the levels and the nations of the players
     * @param _grants    the permissions kept for good
     * @param _events    where the purchases and the sales are announced
     */
    public Shops(Map<String, Shop> _shops, ItemCatalog _catalog, Wallet _wallet, Customers _customers, Grants _grants,
            EventPublisher _events)
    {
        this.m_shops = Map.copyOf(_shops);
        this.m_catalog = _catalog;
        this.m_items = new InventoryItems(_catalog);
        this.m_wallet = _wallet;
        this.m_customers = _customers;
        this.m_grants = _grants;
        this.m_events = _events;
    }

    /**
     * Find a shop.
     *
     * @param _name the name of the shop
     * @return the shop, empty if none has this name
     */
    public Optional<Shop> find(String _name)
    {
        return Optional.ofNullable(m_shops.get(_name));
    }

    /**
     * Get every shop.
     *
     * @return the shops
     */
    public Collection<Shop> all()
    {
        return m_shops.values();
    }

    /**
     * Change the permissions on sale in the rotating shops.
     *
     * @param _onSale the permissions that can be bought now
     */
    public void putOnSale(Set<String> _onSale)
    {
        m_onSale = Set.copyOf(_onSale);
    }

    /**
     * Get the articles that the menu of a shop shows now.
     *
     * @param _shop the shop
     * @return the articles that can be bought, in order
     */
    public List<Article> visibleArticles(Shop _shop)
    {
        return _shop.visibleArticles(m_onSale);
    }

    /**
     * Create the item of an article, to show it.
     *
     * @param _article the article
     * @return the item, empty if the catalog cannot create it
     */
    public Optional<ItemStack> iconOf(ItemArticle _article)
    {
        return m_catalog.create(_article.item(), _article.amount());
    }

    /**
     * Tell if a player already has a permission of a shop.
     *
     * @param _player  the player
     * @param _article the permission
     * @return whether the player owns it
     */
    public boolean owns(Player _player, PermissionArticle _article)
    {
        return m_grants.owns(_player, _article.permission());
    }

    /**
     * Recognize an item of the catalog.
     *
     * @param _item the item
     * @return its identifier, empty if it is not in the catalog
     */
    public Optional<String> identify(ItemStack _item)
    {
        return m_catalog.identify(_item);
    }

    /**
     * Tell if a player has the level of a shop.
     *
     * @param _player the player
     * @param _shop   the shop
     * @return whether the player can use it
     */
    public boolean canUse(Player _player, Shop _shop)
    {
        return m_customers.canUse(_player, _shop.name());
    }

    /**
     * Get the price of an article for a player.
     *
     * @param _player  the player
     * @param _shop    the shop
     * @param _article the article
     * @return the price, in the currency of the article
     */
    public BigDecimal priceFor(Player _player, Shop _shop, Article _article)
    {
        return PriceCalculator.price(_shop.side(), _article, m_customers.pricePercent(_player, _shop.side()));
    }

    /**
     * Get the prices of an item for a player.
     *
     * @param _player  the player
     * @param _shop    the shop
     * @param _article the item
     * @return the price to buy it and to sell it back
     */
    public Quote quote(Player _player, Shop _shop, ItemArticle _article)
    {
        return PriceCalculator.quote(_shop.side(), _article, m_customers.pricePercent(_player, _shop.side()));
    }

    /**
     * Buy an item with money. The space is checked before the payment, and the money is given back if the item cannot be
     * given.
     *
     * @param _player  the player
     * @param _shop    the shop
     * @param _article the item
     * @param _shown   the price that the menu showed
     * @return how it ended
     */
    public PurchaseResult buy(Player _player, Shop _shop, ItemArticle _article, BigDecimal _shown)
    {
        BigDecimal price = quote(_player, _shop, _article).buy();
        Optional<ItemStack> item = !_shop.isOnSale(_article, m_onSale) ? Optional.empty() : m_catalog.create(_article.item(), _article.amount());
        Optional<PurchaseResult> refusal = item.isEmpty() ? Optional.of(PurchaseResult.UNAVAILABLE)
                : refusal(_player, _shop, price.compareTo(_shown) > 0, item.get());
        if (refusal.isPresent())
        {
            return refusal.get();
        }
        boolean isFree = isFree(_player);
        if (!isFree && !m_wallet.pay(_player, price, Reason.SHOP))
        {
            return PurchaseResult.NOT_ENOUGH_MONEY;
        }
        if (!ItemGiver.give(_player.getInventory(), List.of(item.orElseThrow())))
        {
            if (!isFree)
            {
                m_wallet.give(_player, price, Reason.REFUND);
            }
            return PurchaseResult.NO_SPACE;
        }
        m_events.publish(new ItemBoughtEvent(_player, _shop.name(), _article.item(), _article.amount(),
                isFree ? BigDecimal.ZERO : price, Currency.MONEY));
        return PurchaseResult.BOUGHT;
    }

    /**
     * Buy a permission, with money or tokens. The answer comes later for tokens, and only if they were taken.
     *
     * @param _player  the player
     * @param _shop    the shop
     * @param _article the permission
     * @param _result  receives how it ended
     */
    public void buy(Player _player, Shop _shop, PermissionArticle _article, Consumer<PurchaseResult> _result)
    {
        if (!_shop.isOnSale(_article, m_onSale))
        {
            _result.accept(PurchaseResult.UNAVAILABLE);
            return;
        }
        if (!canUse(_player, _shop))
        {
            _result.accept(PurchaseResult.LOCKED);
            return;
        }
        if (m_grants.owns(_player, _article.permission()))
        {
            _result.accept(PurchaseResult.OWNED);
            return;
        }
        if (_article.currency() == Currency.TOKENS)
        {
            m_grants.sell(_player, Purchase.of(_article.price(), Reason.SKIN, _article.permission()), _article.permission(),
                    () -> announce(_player, _shop, _article, BigDecimal.valueOf(_article.price()), _result));
            return;
        }
        BigDecimal price = priceFor(_player, _shop, _article);
        if (!isFree(_player) && !m_wallet.pay(_player, price, Reason.SHOP))
        {
            _result.accept(PurchaseResult.NOT_ENOUGH_MONEY);
            return;
        }
        m_grants.grant(_player, _article.permission());
        announce(_player, _shop, _article, isFree(_player) ? BigDecimal.ZERO : price, _result);
    }

    /**
     * Sell items back. The items are taken first, counted, and only that number is paid. They are given back if the
     * payment fails.
     *
     * @param _player  the player
     * @param _shop    the shop
     * @param _article the item
     * @param _isAll   whether to sell up to {@value #MOST_SOLD} items instead of one
     * @return what was sold
     */
    public Sale sell(Player _player, Shop _shop, ItemArticle _article, boolean _isAll)
    {
        PlayerInventory inventory = _player.getInventory();
        ItemStack[] before = inventory.getStorageContents();
        ItemStack[] after = before.clone();
        int taken = m_items.take(after, _article.item(), _isAll ? MOST_SOLD : 1);
        if (taken == 0)
        {
            return Sale.NONE;
        }
        inventory.setStorageContents(after);
        BigDecimal paid = quote(_player, _shop, _article).sell().multiply(BigDecimal.valueOf(taken));
        if (!m_wallet.give(_player, paid, Reason.SALE))
        {
            inventory.setStorageContents(before);
            return Sale.NONE;
        }
        m_events.publish(new ItemSoldEvent(_player, _shop.name(), _article.item(), taken, paid));
        return new Sale(taken, paid);
    }

    private Optional<PurchaseResult> refusal(Player _player, Shop _shop, boolean _isDearer, ItemStack _item)
    {
        if (!canUse(_player, _shop))
        {
            return Optional.of(PurchaseResult.LOCKED);
        }
        if (_isDearer)
        {
            return Optional.of(PurchaseResult.PRICE_CHANGED);
        }
        if (!ItemGiver.hasSpace(_player.getInventory(), List.of(_item)))
        {
            return Optional.of(PurchaseResult.NO_SPACE);
        }
        return Optional.empty();
    }

    private void announce(Player _player, Shop _shop, PermissionArticle _article, BigDecimal _price,
            Consumer<PurchaseResult> _result)
    {
        m_events.publish(new ItemBoughtEvent(_player, _shop.name(), _article.permission(), 1, _price, _article.currency()));
        _result.accept(PurchaseResult.BOUGHT);
    }

    private static boolean isFree(Player _player)
    {
        return _player.getGameMode() == GameMode.CREATIVE && TradePermission.FREE.isGivenTo(_player);
    }
}
