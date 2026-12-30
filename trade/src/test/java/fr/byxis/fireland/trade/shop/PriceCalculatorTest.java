package fr.byxis.fireland.trade.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PriceCalculatorTest
{
    private static final ItemArticle MP5 = new ItemArticle("hk_mp5", 1, 1500, 375, false);

    @ParameterizedTest
    @CsvSource({
        "100, 1500, 375",
        "95, 1425, 375",
        "80, 1200, 375",
        "115, 1725, 375"
    })
    void changesThePriceOfASideButNotTheSale(int _percent, String _buy, String _sell)
    {
        Quote quote = PriceCalculator.quote(Side.STATE, MP5, _percent);

        assertEquals(0, new BigDecimal(_buy).compareTo(quote.buy()));
        assertEquals(0, new BigDecimal(_sell).compareTo(quote.sell()));
    }

    @Test
    void neverChangesThePriceOfANeutralShop()
    {
        Quote quote = PriceCalculator.quote(Side.NEUTRAL, MP5, 80);

        assertEquals(0, new BigDecimal("1500").compareTo(quote.buy()));
    }

    @Test
    void roundsAHalfToTheNearestEvenNumber()
    {
        ItemArticle bolt = new ItemArticle("crossbow_bolt", 1, 13, 2, false);
        ItemArticle ammo = new ItemArticle("ammo", 1, 30, 2, false);

        assertEquals(new BigDecimal("12"), PriceCalculator.quote(Side.OUTCASTS, bolt, 95).buy());
        assertEquals(new BigDecimal("34"), PriceCalculator.quote(Side.OUTCASTS, ammo, 115).buy());
    }

    @ParameterizedTest
    @CsvSource({
        "100, 1000, 900, 800",
        "80, 1000, 900, 640",
        "95, 13, 13, 10",
        "100, 10, 2, 2"
    })
    void neverBuysBackAboveEightyPercentOfThePricePaid(int _percent, int _price, int _sell, String _expected)
    {
        ItemArticle article = new ItemArticle("pass", 1, _price, Math.min(_sell, _price), false);

        Quote quote = PriceCalculator.quote(Side.STATE, article, _percent);

        assertEquals(0, new BigDecimal(_expected).compareTo(quote.sell()));
    }

    @Test
    void neverChangesThePriceOfAPermission()
    {
        PermissionArticle skin = new PermissionArticle("skin.ak", Material.NETHERITE_HOE, 0, "AK", Currency.TOKENS, 300, false);
        PermissionArticle pet = new PermissionArticle("pet.dog", Material.WOLF_SPAWN_EGG, 0, "Dog", Currency.MONEY, 15000, false);

        assertEquals(0, new BigDecimal("300").compareTo(PriceCalculator.price(Side.STATE, skin, 80)));
        assertEquals(0, new BigDecimal("15000").compareTo(PriceCalculator.price(Side.STATE, pet, 80)));
    }
}
