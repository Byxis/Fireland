package fr.byxis.fireland.progression.level;

import fr.byxis.fireland.progression.config.FileSection;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * What the levels give and the shops that they open, read from {@code levels.yml}.
 */
public final class LevelFile
{
    private static final String NAME = "levels.yml";
    private static final String MONEY = "money-per-level";
    private static final String REWARDS = "rewards";
    private static final String SHOPS = "shops";
    private static final String TOKENS = "tokens";
    private static final String ITEM = "item";
    private static final String PET = "pet";

    private final int m_moneyPerLevel;
    private final Map<Integer, LevelReward> m_rewards = new HashMap<>();
    private final Map<String, Integer> m_shops = new HashMap<>();

    private LevelFile(FileSection _file, int _maximum, Predicate<String> _items)
    {
        _file.allowOnly(MONEY, REWARDS, SHOPS);
        this.m_moneyPerLevel = _file.number(MONEY, 0);
        FileSection rewards = _file.section(REWARDS);
        for (int level : rewards.numberedKeys(1, _maximum))
        {
            m_rewards.put(level, readReward(level, rewards.section(String.valueOf(level)), _items));
        }
        FileSection shops = _file.section(SHOPS);
        shops.keys().forEach(shop -> m_shops.put(shop, shops.number(shop, 0, _maximum)));
    }

    /**
     * Read the file from the folder of the plugin, and create it if it does not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @param _maximum   the last level
     * @param _items     tells if an item exists
     * @return the rewards and the shops
     * @throws IllegalStateException if a value is not valid
     */
    public static LevelFile load(Path _folder, ClassLoader _resources, int _maximum, Predicate<String> _items)
    {
        return new LevelFile(FileSection.load(_folder, NAME, _resources), _maximum, _items);
    }

    /**
     * Get what a level gives.
     *
     * @param _level the level
     * @return the reward
     */
    public LevelReward rewardOf(int _level)
    {
        return m_rewards.getOrDefault(_level, new LevelReward(moneyOf(_level), 0, null, null));
    }

    /**
     * Get the level that opens a shop.
     *
     * @param _shop the name of the shop
     * @return the level, 0 if the shop is open to everybody
     */
    public int levelOfShop(String _shop)
    {
        return m_shops.getOrDefault(_shop, 0);
    }

    private LevelReward readReward(int _level, FileSection _reward, Predicate<String> _items)
    {
        _reward.allowOnly(TOKENS, ITEM, PET);
        int tokens = _reward.keys().contains(TOKENS) ? _reward.number(TOKENS, 1) : 0;
        String item = _reward.text(ITEM).orElse(null);
        _reward.check(item == null || _items.test(item), ITEM, "is not an item of items.yml");
        return new LevelReward(moneyOf(_level), tokens, item, _reward.text(PET).orElse(null));
    }

    private int moneyOf(int _level)
    {
        return _level * m_moneyPerLevel;
    }
}
