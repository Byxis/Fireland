package fr.byxis.fireland.progression.nation;

import fr.byxis.fireland.progression.config.FileSection;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The ranks of the nations and what they change, read from {@code nations.yml}.
 */
public final class NationRules
{
    /** The highest rank. */
    public static final int HIGHEST_RANK = 4;

    private static final String NAME = "nations.yml";
    private static final int PERCENT = 100;
    private static final String DISCOUNT = "discount-per-rank";
    private static final String RANKS = "ranks";
    private static final String STATE = "state";
    private static final String OUTCASTS = "outcasts";
    private static final String CHANGE = "change";
    private static final String TOKENS = "tokens";
    private static final String MONEY = "money";

    private final int m_discountPerRank;
    private final Map<Nation, List<Integer>> m_thresholds = new EnumMap<>(Nation.class);
    private final List<ChangePrice> m_changePrices = new ArrayList<>();

    private NationRules(FileSection _file)
    {
        _file.allowOnly(DISCOUNT, RANKS, CHANGE);
        this.m_discountPerRank = _file.number(DISCOUNT, 0, PERCENT / HIGHEST_RANK);
        FileSection ranks = _file.section(RANKS);
        ranks.allowOnly(STATE, OUTCASTS);
        m_thresholds.put(Nation.STATE, readThresholds(ranks, STATE));
        m_thresholds.put(Nation.OUTCASTS, readThresholds(ranks, OUTCASTS));
        FileSection prices = _file.section(CHANGE);
        prices.numberedKeys(0, HIGHEST_RANK);
        for (int rank = 0; rank <= HIGHEST_RANK; rank++)
        {
            FileSection price = prices.section(String.valueOf(rank));
            price.allowOnly(TOKENS, MONEY);
            m_changePrices.add(new ChangePrice(price.number(TOKENS, 0), price.number(MONEY, 0)));
        }
    }

    /**
     * Read the file from the folder of the plugin, and create it if it does not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @return the rules
     * @throws IllegalStateException if a value is not valid
     */
    public static NationRules load(Path _folder, ClassLoader _resources)
    {
        return new NationRules(FileSection.load(_folder, NAME, _resources));
    }

    /**
     * Get the rank of a player.
     *
     * @param _allegiance the nation and the kills
     * @return the rank, from 0 to {@link #HIGHEST_RANK}
     */
    public int rankOf(Allegiance _allegiance)
    {
        return (int) thresholds(_allegiance).stream().filter(kills -> kills <= _allegiance.kills()).count();
    }

    /**
     * Get the kills that the next rank needs.
     *
     * @param _allegiance the nation and the kills
     * @return the total of kills, or empty if there is no next rank
     */
    public Optional<Integer> killsOfNextRank(Allegiance _allegiance)
    {
        return thresholds(_allegiance).stream().filter(kills -> kills > _allegiance.kills()).findFirst();
    }

    /**
     * Change the price of a merchant: cheaper at home, more expensive in the other nation.
     *
     * @param _allegiance the nation and the kills of the player
     * @param _merchant   the nation of the merchant
     * @param _price      the normal price
     * @return the price for this player
     */
    public double priceFor(Allegiance _allegiance, Nation _merchant, double _price)
    {
        if (_merchant == Nation.NEUTRAL || _allegiance.nation() == Nation.NEUTRAL)
        {
            return _price;
        }
        int change = rankOf(_allegiance) * m_discountPerRank;
        int percent = _merchant == _allegiance.nation() ? PERCENT - change : PERCENT + change;
        return _price * percent / PERCENT;
    }

    /**
     * Get the price to choose another nation.
     *
     * @param _allegiance the nation and the kills
     * @return the price
     */
    public ChangePrice changePrice(Allegiance _allegiance)
    {
        return m_changePrices.get(rankOf(_allegiance));
    }

    private List<Integer> thresholds(Allegiance _allegiance)
    {
        return m_thresholds.getOrDefault(_allegiance.nation(), List.of());
    }

    private static List<Integer> readThresholds(FileSection _ranks, String _nation)
    {
        List<Integer> thresholds = _ranks.numbers(_nation);
        _ranks.check(thresholds.size() == HIGHEST_RANK, _nation, "must have " + HIGHEST_RANK + " numbers");
        int previous = 0;
        for (int kills : thresholds)
        {
            _ranks.check(kills > previous, _nation, "must go from the smallest to the largest, above 0");
            previous = kills;
        }
        return thresholds;
    }
}
