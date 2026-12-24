package fr.byxis.fireland.nest.reward;

import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.token.Tokens;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.items.ItemGiver;
import fr.byxis.fireland.nest.NestLinks;
import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.definition.NestReward;
import fr.byxis.fireland.nest.file.NestSettings;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * What each member receives after a success, besides the chests. Everything is saved with the world, so a crash cancels the
 * success and its rewards together.
 */
public class Rewards
{
    private final SessionStore<Completions> m_completions;
    private final Pets m_pets;
    private final Tokens m_tokens;
    private final ItemCatalog m_items;
    private final NestLinks m_links;
    private final NestSettings m_settings;
    private final Logger m_logger;

    /**
     * Create the service.
     *
     * @param _completions what the connected players did
     * @param _pets        lets the players use the pets that they won
     * @param _tokens      the tokens
     * @param _items       creates the trophies
     * @param _links       gives what belongs to other modules
     * @param _settings    the delay and the bonuses
     * @param _logger      reports a trophy that cannot be created
     */
    public Rewards(SessionStore<Completions> _completions, Pets _pets, Tokens _tokens, ItemCatalog _items, NestLinks _links,
            NestSettings _settings, Logger _logger)
    {
        this.m_completions = _completions;
        this.m_pets = _pets;
        this.m_tokens = _tokens;
        this.m_items = _items;
        this.m_links = _links;
        this.m_settings = _settings;
        this.m_logger = _logger;
    }

    /**
     * Get what a player did.
     *
     * @param _player a connected player
     * @return the successes
     */
    public Completions completionsOf(UUID _player)
    {
        return m_completions.find(_player).orElse(Completions.NONE);
    }

    /**
     * Count a success and give its rewards.
     *
     * @param _player     a connected player
     * @param _nest       the nest
     * @param _difficulty the difficulty of the expedition
     * @param _now        the current date
     * @return what the player received
     */
    public GivenReward give(Player _player, Nest _nest, Difficulty _difficulty, Instant _now)
    {
        UUID uuid = _player.getUniqueId();
        boolean isDue = completionsOf(uuid).isRewardDue(_nest.id(), m_settings.rewardDelay(), _now);
        NestReward reward = _nest.reward();
        String pet = givePet(_player, reward.pet());
        m_completions.update(uuid, current -> current.withSuccess(_nest.id(), isDue, pet, _now));
        if (!isDue)
        {
            return new GivenReward(0, 0, null, pet);
        }
        int tokens = reward.tokens() == 0 ? 0 : reward.tokens() + m_settings.bonuses().get(_difficulty).tokens();
        m_tokens.give(uuid, tokens, Reason.ESSAIM, _nest.id());
        if (reward.experience() > 0)
        {
            m_links.giveExperience().accept(_player, reward.experience());
        }
        return new GivenReward(tokens, reward.experience(), giveTrophy(_player, reward.item()), pet);
    }

    private @Nullable String givePet(Player _player, @Nullable String _pet)
    {
        if (_pet == null || _player.hasPermission(_pet))
        {
            return null;
        }
        m_pets.give(_player, _pet);
        return _pet;
    }

    private @Nullable String giveTrophy(Player _player, @Nullable String _item)
    {
        if (_item == null)
        {
            return null;
        }
        Optional<ItemStack> trophy = m_items.create(_item, 1);
        if (trophy.isEmpty())
        {
            m_logger.log(Level.SEVERE, "{0} did not receive the trophy {1}, because it cannot be created",
                    new Object[] {_player.getName(), _item});
            return null;
        }
        if (!ItemGiver.give(_player.getInventory(), List.of(trophy.get())))
        {
            _player.getWorld().dropItem(_player.getLocation(), trophy.get()).setOwner(_player.getUniqueId());
        }
        return _item;
    }
}
