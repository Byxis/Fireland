package fr.byxis.fireland.trade.shop;

import fr.byxis.fireland.core.message.Language;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A shop and what it sells, in the order of the menu.
 *
 * @param name       the name used by the commands, the NPCs and the levels
 * @param side       the nation of the shop
 * @param isRotating whether the staff chooses the articles on sale with /skins, instead of the hidden flag
 * @param articles   every article, the hidden ones included
 * @param titles     the title of the menu in each language
 */
public record Shop(String name, Side side, boolean isRotating, List<Article> articles,
                   Map<Language, String> titles)
{
    /**
     * Create a shop.
     */
    public Shop
    {
        articles = List.copyOf(articles);
        titles = Map.copyOf(titles);
    }

    /**
     * Get the articles that the menu shows.
     *
     * @param _onSale the permissions on sale, used only by a rotating shop
     * @return the visible articles, in order
     */
    public List<Article> visibleArticles(Set<String> _onSale)
    {
        return articles.stream().filter(article -> isOnSale(article, _onSale)).toList();
    }

    /**
     * Tell if an article can be bought now.
     *
     * @param _article the article
     * @param _onSale  the permissions on sale, used only by a rotating shop
     * @return whether the menu shows it and a click can buy it
     */
    public boolean isOnSale(Article _article, Set<String> _onSale)
    {
        if (isRotating && _article instanceof PermissionArticle permission)
        {
            return _onSale.contains(permission.permission());
        }
        return !_article.isHidden();
    }

    /**
     * Get the title of the menu.
     *
     * @param _language the language of the player
     * @return the title, or the name of the shop if the file has none in this language
     */
    public String titleIn(Language _language)
    {
        return titles.getOrDefault(_language, name);
    }

    /**
     * Find the article of an item, to buy it or to sell it back.
     *
     * @param _item the identifier of the item
     * @return the article, empty if the shop does not trade this item
     */
    public Optional<ItemArticle> findItem(String _item)
    {
        return articles.stream()
                .filter(ItemArticle.class::isInstance)
                .map(ItemArticle.class::cast)
                .filter(article -> article.item().equals(_item))
                .findFirst();
    }
}
