package fr.byxis.fireland.trade.shop;

import org.bukkit.Material;

/**
 * A permission given for good, such as a skin or a familiar. It is never sold back.
 *
 * @param permission the permission given
 * @param icon       what the menu shows
 * @param model      the custom model of the icon, 0 for none
 * @param name       the name in the menu, in MiniMessage
 * @param currency   what it is paid with
 * @param price      its price
 * @param isHidden   whether the menu leaves it out
 */
public record PermissionArticle(String permission, Material icon, int model, String name, Currency currency, int price, boolean isHidden)
        implements Article
{
    /**
     * Create an article.
     *
     * @throws IllegalArgumentException if the price is negative
     */
    public PermissionArticle
    {
        if (price < 0)
        {
            throw new IllegalArgumentException("The article " + permission + " cannot cost " + price);
        }
    }
}
