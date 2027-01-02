package fr.byxis.fireland.faction.bounty;

import fr.byxis.fireland.common.task.Background;
import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.wallet.Wallet;
import fr.byxis.fireland.faction.FactionPermission;
import fr.byxis.fireland.faction.FactionRules;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Refusal;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.entity.Player;

/**
 * The money offered for some players, in memory and saved with the world, at the same moment as the pockets. Call every method
 * on the main thread.
 */
public class Bounties
{
    private final BountyRepository m_repository;
    private final Background m_background;
    private final Factions m_factions;
    private final FactionRules m_rules;
    private final Wallet m_wallet;
    private final EventPublisher m_events;
    private final Clock m_clock;
    private final Logger m_logger;
    private final Map<UUID, Bounty> m_bounties = new HashMap<>();
    private Map<UUID, Bounty> m_saved = Map.of();

    /**
     * Create the list, which is empty until it is loaded.
     *
     * @param _repository reads and writes the bounties
     * @param _background runs what uses the database
     * @param _factions   the factions, whose members cannot hunt each other
     * @param _rules      how long a bounty lasts
     * @param _wallet     the pocket money
     * @param _events     announces the payments
     * @param _clock      the current date
     * @param _logger     where the failures are written
     */
    Bounties(BountyRepository _repository, Background _background, Factions _factions, FactionRules _rules,
            Wallet _wallet, EventPublisher _events, Clock _clock, Logger _logger)
    {
        this.m_repository = _repository;
        this.m_background = _background;
        this.m_factions = _factions;
        this.m_rules = _rules;
        this.m_wallet = _wallet;
        this.m_events = _events;
        this.m_clock = _clock;
        this.m_logger = _logger;
    }

    /**
     * Read the bounties. It blocks, so call it when the server starts.
     */
    void load()
    {
        m_repository.load().forEach(bounty -> m_bounties.put(bounty.target(), bounty));
        m_saved = Map.copyOf(m_bounties);
    }

    /**
     * Get the money offered for a player.
     *
     * @param _player the player
     * @return the money, or 0 without a bounty
     */
    public long amountOn(UUID _player)
    {
        return find(_player).map(Bounty::amount).orElse(0L);
    }

    /**
     * Get when the bounty of a player ends.
     *
     * @param _player the player
     * @return the date, or empty without a bounty
     */
    public Optional<Instant> endOn(UUID _player)
    {
        return find(_player).map(this::endOf);
    }

    /**
     * Get the players who have a bounty.
     *
     * @return the targets, connected or not
     */
    public Set<UUID> targets()
    {
        forgetOldOnes();
        return Set.copyOf(m_bounties.keySet());
    }

    /**
     * Get every bounty.
     *
     * @return the bounties, from the largest to the smallest
     */
    List<Bounty> all()
    {
        forgetOldOnes();
        return m_bounties.values().stream().sorted(Comparator.comparingLong(Bounty::amount).reversed()).toList();
    }

    /**
     * Tell why a player cannot put a bounty on another one.
     *
     * @param _player who offers the money
     * @param _target the other player, or the same one
     * @return the reason, or empty if it is allowed
     */
    public Optional<MessageKey> refuse(Player _player, UUID _target)
    {
        if (_player.getUniqueId().equals(_target))
        {
            return _player.hasPermission(FactionPermission.BOUNTY_SELF.path())
                    ? Optional.empty()
                    : Optional.of(BountyMessage.REFUSED_YOURSELF);
        }
        return m_factions.membersOf(_player.getUniqueId()).contains(_target)
                ? Optional.of(BountyMessage.REFUSED_SAME_FACTION)
                : Optional.empty();
    }

    /**
     * Offer money for a connected player. It is added to the bounty that the player already has.
     *
     * @param _player who pays
     * @param _target the other player
     * @param _amount the money, at least 1
     * @return why it is refused, or empty if it is done
     */
    Optional<MessageKey> offer(Player _player, Player _target, int _amount)
    {
        if (_amount <= 0)
        {
            throw new IllegalArgumentException("The amount must be positive: " + _amount);
        }
        Optional<MessageKey> refusal = _target.isOnline()
                ? refuse(_player, _target.getUniqueId())
                : Optional.of(BountyMessage.REFUSED_AWAY);
        if (refusal.isPresent())
        {
            return refusal;
        }
        if (!m_wallet.pay(_player, BigDecimal.valueOf(_amount), Reason.BOUNTY))
        {
            return Optional.of(Refusal.POCKET_EMPTY);
        }
        Instant now = now();
        UUID target = _target.getUniqueId();
        m_bounties.put(target, find(target).orElse(new Bounty(target, 0, now)).raise(_amount, now));
        return Optional.empty();
    }

    /**
     * Give the bounty of a player to their killer. It stays when they are allies, or were a short time ago.
     *
     * @param _killer who killed
     * @param _target who died
     */
    void claim(Player _killer, Player _target)
    {
        UUID target = _target.getUniqueId();
        Optional<Bounty> found = find(target);
        if (found.isEmpty() || _killer.getUniqueId().equals(target) || m_factions.wereTogether(_killer.getUniqueId(),
                target, now().minus(m_rules.formerAlly())))
        {
            return;
        }
        long amount = found.get().amount();
        if (m_wallet.give(_killer, BigDecimal.valueOf(amount), Reason.BOUNTY))
        {
            m_bounties.remove(target);
            m_events.publish(new BountyPaidEvent(_killer, _target, amount));
        }
        else
        {
            m_logger.log(Level.WARNING, "{0} cannot receive a bounty of {1} $, so it stays",
                    new Object[] {_killer.getName(), amount});
        }
    }

    /**
     * Get when a bounty ends.
     *
     * @param _bounty the bounty
     * @return the date
     */
    Instant endOf(Bounty _bounty)
    {
        return _bounty.endsAt(m_rules.bounty());
    }

    /**
     * Save what changed. The work is done off the main thread.
     */
    void save()
    {
        forgetOldOnes();
        Map<UUID, Bounty> bounties = Map.copyOf(m_bounties);
        if (!bounties.equals(m_saved))
        {
            m_background.run(() -> m_repository.save(bounties.values()), () -> m_saved = bounties,
                    () -> m_logger.log(Level.SEVERE, "{0} bounties are not saved yet", bounties.size()));
        }
    }

    private Optional<Bounty> find(UUID _player)
    {
        return Optional.ofNullable(m_bounties.get(_player)).filter(bounty -> !isOver(bounty));
    }

    private void forgetOldOnes()
    {
        m_bounties.values().removeIf(this::isOver);
    }

    private boolean isOver(Bounty _bounty)
    {
        return !m_clock.instant().isBefore(endOf(_bounty));
    }

    private Instant now()
    {
        return m_clock.instant().truncatedTo(ChronoUnit.SECONDS);
    }
}
