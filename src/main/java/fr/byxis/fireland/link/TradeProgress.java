package fr.byxis.fireland.link;

import fr.byxis.fireland.progression.ProgressionModule;
import fr.byxis.fireland.progression.quest.QuestAction;
import fr.byxis.fireland.trade.shop.Currency;
import fr.byxis.fireland.trade.shop.ItemBoughtEvent;
import fr.byxis.fireland.trade.shop.ItemSoldEvent;
import fr.byxis.fireland.trade.workshop.ItemCraftedEvent;
import fr.byxis.fireland.trade.workshop.RecipeLearnedEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Give the purchases, the sales and the items made to the quests, and the experience of a learned recipe to the levels.
 */
public final class TradeProgress implements Listener
{
    private final ProgressionModule m_progression;

    /**
     * Create the link.
     *
     * @param _progression the levels and the quests
     */
    public TradeProgress(ProgressionModule _progression)
    {
        this.m_progression = _progression;
    }

    /**
     * Count a purchase with money.
     *
     * @param _event the purchase
     */
    @EventHandler
    public void onBought(ItemBoughtEvent _event)
    {
        if (_event.getCurrency() == Currency.MONEY)
        {
            m_progression.quests().record(_event.getPlayer(), new QuestAction.Buy(_event.getPrice().intValue()));
        }
    }

    /**
     * Count a sale.
     *
     * @param _event the sale
     */
    @EventHandler
    public void onSold(ItemSoldEvent _event)
    {
        m_progression.quests().record(_event.getPlayer(), new QuestAction.Sell(_event.getPrice().intValue()));
    }

    /**
     * Count an item made. A broken item does not count for the quests.
     *
     * @param _event the item made
     */
    @EventHandler
    public void onCrafted(ItemCraftedEvent _event)
    {
        if (!_event.isBroken())
        {
            m_progression.quests().record(_event.getPlayer(), new QuestAction.Craft(1));
        }
    }

    /**
     * Give the experience of a learned recipe.
     *
     * @param _event the recipe learned
     */
    @EventHandler
    public void onLearned(RecipeLearnedEvent _event)
    {
        m_progression.levels().addExperience(_event.getPlayer(), _event.getExperience());
    }
}
