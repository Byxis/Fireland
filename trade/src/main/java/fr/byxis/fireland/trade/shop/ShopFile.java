package fr.byxis.fireland.trade.shop;

import fr.byxis.fireland.core.config.ConfigurationFile;
import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.trade.file.FileValues;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The shops, read from {@code shops.yml}.
 */
public final class ShopFile
{
    /** The name of the file. */
    public static final String NAME = "shops.yml";

    private static final String SIDE = "side";
    private static final String ARTICLES = "articles";
    private static final String ITEM = "item";
    private static final String AMOUNT = "amount";
    private static final String PRICE = "price";
    private static final String SELL = "sell";
    private static final String TOKENS = "tokens";
    private static final String PERMISSION = "permission";
    private static final String ICON = "icon";
    private static final String NAME_KEY = "name";
    private static final String HIDDEN = "hidden";
    private static final String ROTATION = "rotation";
    private static final String TITLE = "name";
    private static final String MODEL = "model";
    private static final Set<String> SHOP_KEYS = Set.of(TITLE, SIDE, ROTATION, ARTICLES);
    private static final Set<String> ITEM_KEYS = Set.of(ITEM, AMOUNT, PRICE, SELL, HIDDEN);
    private static final Set<String> PERMISSION_KEYS = Set.of(PERMISSION, ICON, MODEL, NAME_KEY, PRICE, TOKENS, HIDDEN);

    private ShopFile()
    {
    }

    /**
     * Read the file of the server folder, written from the shipped one the first time.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @return the shops, by name
     * @throws IllegalStateException if a shop is wrong
     */
    public static Map<String, Shop> load(Path _folder, ClassLoader _resources)
    {
        return read(ConfigurationFile.load(_folder, NAME, _resources));
    }

    /**
     * Read the shops of a file.
     *
     * @param _file the content of the file
     * @return the shops, by name, in the order of the file
     * @throws IllegalStateException if a shop is wrong
     */
    public static Map<String, Shop> read(ConfigurationSection _file)
    {
        Map<String, Shop> shops = new LinkedHashMap<>();
        for (String name : _file.getKeys(false))
        {
            FileValues shop = FileValues.of(NAME, name, _file.getConfigurationSection(name), SHOP_KEYS);
            Side side = shop.has(SIDE) ? shop.choice(Side.class, SIDE) : Side.NEUTRAL;
            List<Article> articles = readArticles(shop, _file.getConfigurationSection(name).getMapList(ARTICLES));
            shops.put(name, new Shop(name, side, shop.flag(ROTATION), articles, readTitles(name, shop)));
        }
        return shops;
    }

    private static Map<Language, String> readTitles(String _shop, FileValues _values)
    {
        ConfigurationSection section = _values.section(TITLE);
        Set<String> codes = Arrays.stream(Language.values()).map(Language::code).collect(Collectors.toSet());
        FileValues titles = FileValues.of(NAME, _shop + "." + TITLE, section, codes);
        Map<Language, String> result = new EnumMap<>(Language.class);
        for (Language language : Language.values())
        {
            result.put(language, titles.text(language.code()));
        }
        return result;
    }

    private static List<Article> readArticles(FileValues _shop, List<Map<?, ?>> _articles)
    {
        _shop.check(!_articles.isEmpty(), "needs at least one article");
        List<Article> articles = new ArrayList<>();
        Set<String> written = new HashSet<>();
        for (Map<?, ?> values : _articles)
        {
            Article article = values.containsKey(ITEM) ? readItem(values) : readPermission(values);
            String key = article instanceof ItemArticle item ? item.item() : ((PermissionArticle) article).permission();
            _shop.check(written.add(key), "sells " + key + " twice");
            articles.add(article);
        }
        return articles;
    }

    private static ItemArticle readItem(Map<?, ?> _values)
    {
        FileValues article = FileValues.of(NAME, String.valueOf(_values.get(ITEM)), _values, ITEM_KEYS);
        int price = article.number(PRICE, 0);
        int sell = article.number(SELL, 0);
        article.check(sell <= price, "is bought back above its price");
        return new ItemArticle(article.text(ITEM), article.number(AMOUNT, 1, 1), price, sell, article.flag(HIDDEN));
    }

    private static PermissionArticle readPermission(Map<?, ?> _values)
    {
        FileValues article = FileValues.of(NAME, String.valueOf(_values.get(PERMISSION)), _values, PERMISSION_KEYS);
        article.check(article.has(PRICE) != article.has(TOKENS), "needs either a price or tokens");
        Currency currency = article.has(TOKENS) ? Currency.TOKENS : Currency.MONEY;
        int price = article.number(currency == Currency.TOKENS ? TOKENS : PRICE, 0);
        Material icon = article.choice(Material.class, ICON);
        article.check(icon.isItem() && !icon.isAir(), "has an icon that is not an item");
        return new PermissionArticle(article.text(PERMISSION), icon, article.number(MODEL, 0, 0), article.text(NAME_KEY),
                currency, price, article.flag(HIDDEN));
    }
}
