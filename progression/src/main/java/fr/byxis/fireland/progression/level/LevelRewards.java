package fr.byxis.fireland.progression.level;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.token.Tokens;
import fr.byxis.fireland.economy.wallet.Wallet;
import fr.byxis.fireland.items.ItemGiver;
import fr.byxis.fireland.progression.player.PlayerProgress;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BiConsumer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Give the rewards of the levels, each one once. A reward that cannot be given entirely stays available.
 */
public class LevelRewards
{
    private final SessionStore<PlayerProgress> m_players;
    private final LevelFile m_levels;
    private final ItemSource m_items;
    private final Wallet m_wallet;
    private final Tokens m_tokens;
    private final BiConsumer<Player, String> m_permissions;

    /**
     * Create the service.
     *
     * @param _players     the data of the connected players
     * @param _levels      the rewards
     * @param _items       creates the items
     * @param _wallet      the pocket money
     * @param _tokens      the tokens
     * @param _permissions gives a permission to a player for ever
     */
    public LevelRewards(SessionStore<PlayerProgress> _players, LevelFile _levels, ItemSource _items, Wallet _wallet,
            Tokens _tokens, BiConsumer<Player, String> _permissions)
    {
        this.m_players = _players;
        this.m_levels = _levels;
        this.m_items = _items;
        this.m_wallet = _wallet;
        this.m_tokens = _tokens;
        this.m_permissions = _permissions;
    }

    /**
     * Tell if a player already took the reward of a level.
     *
     * @param _player the player
     * @param _level  the level
     * @return whether it was taken
     */
    public boolean isTaken(Player _player, int _level)
    {
        return find(_player).rewards().contains(_level);
    }

    /**
     * Get what a level gives.
     *
     * @param _level the level
     * @return the reward
     */
    public LevelReward rewardOf(int _level)
    {
        return m_levels.rewardOf(_level);
    }

    /**
     * Give the reward of a level.
     *
     * @param _player the player
     * @param _level  the level
     * @return what happened
     */
    public Result claim(Player _player, int _level)
    {
        PlayerProgress progress = find(_player);
        if (progress.level().level() < _level)
        {
            return Result.TOO_LOW;
        }
        if (progress.rewards().contains(_level))
        {
            return Result.ALREADY_TAKEN;
        }
        LevelReward reward = rewardOf(_level);
        Optional<ItemStack> item = Optional.ofNullable(reward.item()).flatMap(m_items::create);
        if (reward.item() != null && item.isEmpty())
        {
            return Result.UNAVAILABLE;
        }
        if (!ItemGiver.give(_player.getInventory(), item.map(List::of).orElse(List.of())))
        {
            return Result.NO_SPACE;
        }
        m_players.update(_player.getUniqueId(), current -> current.withReward(_level));
        m_wallet.give(_player, BigDecimal.valueOf(reward.money()), Reason.LEVEL);
        m_tokens.give(_player.getUniqueId(), reward.tokens(), Reason.LEVEL, String.valueOf(_level));
        if (reward.pet() != null)
        {
            m_permissions.accept(_player, reward.pet());
        }
        return Result.GIVEN;
    }

    private PlayerProgress find(Player _player)
    {
        return m_players.find(_player.getUniqueId()).orElse(PlayerProgress.START);
    }

    /**
     * What happens when a player asks for a reward.
     */
    public enum Result implements MessageKey
    {
        /** The player received everything. */
        GIVEN,
        /** The player did not reach the level. */
        TOO_LOW,
        /** The player already received it. */
        ALREADY_TAKEN,
        /** The inventory is full. */
        NO_SPACE,
        /** The item cannot be created now. */
        UNAVAILABLE;

        @Override
        public String path()
        {
            return "progression.reward." + name().toLowerCase(Locale.ROOT).replace('_', '-');
        }
    }
}
