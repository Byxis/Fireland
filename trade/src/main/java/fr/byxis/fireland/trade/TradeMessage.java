package fr.byxis.fireland.trade;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the trade module.
 */
public enum TradeMessage implements MessageKey
{
    /** The title of the menu of the skins on sale. */
    SKINS_SALE_TITLE("skins.sale.title"),
    /** The button that shows the skins on sale. */
    SKINS_SALE_OPEN("skins.sale.open"),
    /** How many skins are on sale. */
    SKINS_SALE_COUNT("skins.sale.count"),
    /** This skin is on sale. */
    SKINS_SALE_YES("skins.sale.chosen"),
    /** This skin is not on sale. */
    SKINS_SALE_NO("skins.sale.left-out"),
    /** A click stops the sale of this skin. */
    SKINS_SALE_REMOVE("skins.sale.remove"),
    /** A click puts this skin on sale. */
    SKINS_SALE_ADD("skins.sale.add"),
    /** The title of the menu of the next rotation. */
    SKINS_NEXT_TITLE("skins.next.title"),
    /** The button that shows the next rotation. */
    SKINS_NEXT_OPEN("skins.next.open"),
    /** How many skins are in the next rotation. */
    SKINS_NEXT_COUNT("skins.next.count"),
    /** This skin is in the next rotation. */
    SKINS_NEXT_YES("skins.next.chosen"),
    /** This skin is not in the next rotation. */
    SKINS_NEXT_NO("skins.next.left-out"),
    /** A click takes this skin out of the next rotation. */
    SKINS_NEXT_REMOVE("skins.next.remove"),
    /** A click adds this skin to the next rotation. */
    SKINS_NEXT_ADD("skins.next.add"),
    /** The next rotation needs at least one skin. */
    SKINS_NEXT_EMPTY("skins.next.empty"),
    /** When the next rotation starts. */
    SKINS_DATE("skins.date.value"),
    /** The next rotation has no date. */
    SKINS_DATE_NONE("skins.date.none"),
    /** A click chooses a first date. */
    SKINS_DATE_CHOOSE("skins.date.choose"),
    /** The clicks that move the date by one day. */
    SKINS_DATE_DAY("skins.date.day"),
    /** The clicks that move the date by one hour. */
    SKINS_DATE_HOUR("skins.date.hour"),
    /** The button that forgets the date. */
    SKINS_DATE_CANCEL("skins.date.cancel"),
    /** The selection stays without its date. */
    SKINS_DATE_CANCEL_ABOUT("skins.date.cancel-about"),
    /** The date must be in the future. */
    SKINS_DATE_PAST("skins.date.past"),
    /** The price of a skin. */
    SKINS_PRICE("skins.price"),
    /** The shop has no skin. */
    SKINS_NONE("skins.none"),
    /** The database does not answer. */
    SKINS_UNAVAILABLE("skins.unavailable"),
    SHOP_TITLE("shop.title"),
    /** The title of the menu of the cosmetic merchant. */
    COSMETICS_TITLE("shop.cosmetics.title"),
    /** The tab of the skins of the weapons. */
    COSMETICS_WEAPONS("shop.cosmetics.tab.weapons"),
    /** The tab of the looks of the bunkers. */
    COSMETICS_BUNKER("shop.cosmetics.tab.bunker"),
    /** The tab of the familiars. */
    COSMETICS_PETS("shop.cosmetics.tab.pets"),
    /** The tab that is open. */
    COSMETICS_TAB_HERE("shop.cosmetics.tab.here"),
    /** A tab that a click opens. */
    COSMETICS_TAB_SEE("shop.cosmetics.tab.see"),
    SHOP_LIST("shop.list"),
    SHOP_UNKNOWN("shop.unknown"),
    SHOP_LOCKED("shop.locked"),
    SHOP_BUY_PRICE("shop.price.buy"),
    SHOP_SELL_PRICE("shop.price.sell"),
    SHOP_TOKEN_PRICE("shop.price.tokens"),
    SHOP_CLICK_BUY("shop.click.buy"),
    SHOP_CLICK_SELL("shop.click.sell"),
    SHOP_OWNED_LINE("shop.owned-line"),
    SHOP_BOUGHT("shop.bought"),
    SHOP_BOUGHT_PERMISSION("shop.bought-skin"),
    SHOP_OWNED("shop.owned"),
    SHOP_NO_LONGER_SOLD("shop.no-longer-sold"),
    SHOP_SOLD("shop.sold"),
    SHOP_NOT_ENOUGH("shop.not-enough"),
    SHOP_NOTHING_TO_SELL("shop.nothing-to-sell"),
    SHOP_NO_SPACE("shop.no-space"),
    SHOP_PRICE_CHANGED("shop.price-changed"),
    WORKSHOP_TITLE("workshop.title"),
    WORKSHOP_RECIPES("workshop.recipes-button"),
    WORKSHOP_RECIPES_ABOUT("workshop.recipes-about"),
    WORKSHOP_RECYCLING("workshop.recycling-button"),
    WORKSHOP_RECYCLING_ABOUT("workshop.recycling-about"),
    WORKSHOP_TRAY_LOCKED("workshop.tray.locked"),
    WORKSHOP_TRAY_LOCKED_ABOUT("workshop.tray.locked-about"),
    WORKSHOP_TRAY_EMPTY("workshop.tray.empty"),
    WORKSHOP_CRAFT_READY("workshop.craft.ready"),
    WORKSHOP_CRAFT_WAIT("workshop.craft.wait"),
    WORKSHOP_SPEED_UP("workshop.speed-up"),
    WORKSHOP_PROTECTED("workshop.craft.protected"),
    WORKSHOP_SPED_UP("workshop.sped-up"),
    WORKSHOP_TAUGHT("workshop.taught"),
    WORKSHOP_FORGOTTEN("workshop.forgotten"),
    WORKSHOP_UNKNOWN_RECIPE("workshop.unknown-recipe"),
    RECIPES_TITLE("workshop.recipes.title"),
    RECIPES_NONE("workshop.recipes.none"),
    RECIPE_MATERIAL_OK("workshop.recipes.material.enough"),
    RECIPE_MATERIAL_MISSING("workshop.recipes.material.missing"),
    RECIPE_DURATION("workshop.recipes.duration"),
    RECIPE_KNOWN("workshop.recipes.known"),
    RECIPE_PROGRESS("workshop.recipes.progress"),
    RECIPE_CLICK_LEARN("workshop.recipes.click.learn"),
    RECIPE_CLICK_START("workshop.recipes.click.start"),
    RECIPE_LEARNED("workshop.recipes.learned"),
    RECIPE_ALREADY_KNOWN("workshop.recipes.already-known"),
    RECIPE_PLAN_MISSING("workshop.recipes.plan-missing"),
    RECIPE_NOT_YET_LEARNED("workshop.recipes.not-yet-learned"),
    CRAFT_STARTED("workshop.craft.started"),
    CRAFT_NO_ROOM("workshop.craft.no-room"),
    CRAFT_MISSING_MATERIALS("workshop.craft.missing-materials"),
    CRAFT_UNKNOWN_RECIPE("workshop.craft.unknown-recipe"),
    CRAFT_TAKEN("workshop.craft.taken"),
    CRAFT_BROKEN("workshop.craft.broken"),
    CRAFT_REFUNDED("workshop.craft.refunded"),
    CRAFT_NO_SPACE("workshop.craft.no-space"),
    CRAFT_NOT_READY("workshop.craft.not-ready"),
    RECYCLING_TITLE("workshop.recycling.title"),
    RECYCLING_DONE("workshop.recycling.done"),
    RECYCLING_NO_SPACE("workshop.recycling.no-space"),
    RECYCLING_GIVEN_BACK("workshop.recycling.given-back"),
    RECYCLING_CONFIRM_TITLE("workshop.recycling.confirm.title"),
    RECYCLING_CONFIRM_YES("workshop.recycling.confirm.recycle"),
    RECYCLING_CONFIRM_NO("workshop.recycling.confirm.keep");

    private final String m_path;

    TradeMessage(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
