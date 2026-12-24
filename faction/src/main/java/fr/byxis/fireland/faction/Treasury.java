package fr.byxis.fireland.faction;

import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.wallet.Wallet;
import fr.byxis.fireland.faction.event.FactionChangedEvent;
import fr.byxis.fireland.faction.event.PerkBoughtEvent;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.function.Function;
import org.bukkit.entity.Player;

/**
 * The money of the factions, and what it buys. The changes that other parts can see are announced with an event. Call it on
 * the main thread.
 */
public class Treasury
{
    private final Factions m_factions;
    private final FactionRules m_rules;
    private final Wallet m_wallet;
    private final EventPublisher m_events;
    private final Rights m_rights;

    /**
     * Create the service.
     *
     * @param _factions the factions
     * @param _rules    the prices and the limits
     * @param _wallet   the pocket money
     * @param _events   announces the changes
     */
    public Treasury(Factions _factions, FactionRules _rules, Wallet _wallet, EventPublisher _events)
    {
        this.m_factions = _factions;
        this.m_rules = _rules;
        this.m_wallet = _wallet;
        this.m_events = _events;
        this.m_rights = new Rights(_factions);
    }

    /**
     * Get how much a deposit would really move, because the treasury has a maximum.
     *
     * @param _faction the faction
     * @param _amount  the money that a player wants to deposit
     * @return the part that fits in the treasury
     */
    public int fitting(Faction _faction, int _amount)
    {
        return Math.clamp(m_rules.levelOf(_faction).money() - _faction.money(), 0, _amount);
    }

    /**
     * Move money from the pocket of a member to the treasury. What does not fit stays in the pocket.
     *
     * @param _player the member
     * @param _amount the money, at least 1
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> deposit(Player _player, int _amount)
    {
        requirePositive(_amount);
        return m_rights.run(_player.getUniqueId(), Role.MEMBER, faction ->
        {
            int fitting = fitting(faction, _amount);
            if (fitting == 0)
            {
                return Optional.of(Refusal.TREASURY_FULL);
            }
            if (!m_wallet.pay(_player, BigDecimal.valueOf(fitting), Reason.FACTION))
            {
                return Optional.of(Refusal.POCKET_EMPTY);
            }
            m_factions.put(faction.withMoney(faction.money() + fitting));
            return Optional.empty();
        });
    }

    /**
     * Move money from the treasury to the pocket of the leader.
     *
     * @param _player the leader
     * @param _amount the money, at least 1
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> withdraw(Player _player, int _amount)
    {
        requirePositive(_amount);
        return pay(_player, _amount, faction -> m_wallet.give(_player, BigDecimal.valueOf(_amount), Reason.FACTION)
                ? put(faction)
                : Optional.of(Refusal.POCKET_FULL));
    }

    /**
     * Give money to a treasury, such as the gain of a zone. What does not fit is lost.
     *
     * @param _faction the number of the faction
     * @param _amount  the money, at least 1
     * @return the money that was added, or 0 if the faction does not exist
     */
    public int give(int _faction, int _amount)
    {
        requirePositive(_amount);
        return m_factions.find(_faction).map(faction ->
        {
            int fitting = fitting(faction, _amount);
            m_factions.put(faction.withMoney(faction.money() + fitting));
            return fitting;
        }).orElse(0);
    }

    /**
     * Take the money that something costs from a treasury. The caller checks who buys it.
     *
     * @param _faction the number of the faction
     * @param _price   the price, at least 1
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> spend(int _faction, int _price)
    {
        requirePositive(_price);
        Optional<Faction> found = m_factions.find(_faction);
        if (found.isEmpty())
        {
            return Optional.of(Refusal.NO_FACTION);
        }
        Faction faction = found.get();
        return faction.money() < _price
                ? Optional.of(Refusal.TREASURY_EMPTY)
                : put(faction.withMoney(faction.money() - _price));
    }

    /**
     * Buy the next level of the faction of the leader.
     *
     * @param _player the leader
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> upgrade(Player _player)
    {
        return m_rights.run(_player.getUniqueId(), Role.LEADER, faction ->
        {
            if (m_rules.nextLevelOf(faction).isEmpty())
            {
                return Optional.of(Refusal.LAST_LEVEL);
            }
            return pay(_player, m_rules.levelOf(faction).money(),
                    paid -> change(faction, paid.withLevel(faction.level() + 1)));
        });
    }

    /**
     * Give any level to a faction, higher or lower. Nobody pays.
     *
     * @param _faction the faction
     * @param _level   the new level
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> setLevel(Faction _faction, int _level)
    {
        return _level < 0 || m_rules.level(_level).isEmpty()
                ? Optional.of(Refusal.LEVEL_UNKNOWN)
                : change(_faction, _faction.withLevel(_level));
    }

    /**
     * Buy a perk for the faction of the leader. Friendly fire is turned off at once, because this is what the perk is for.
     *
     * @param _player the leader
     * @param _perk   the perk
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> buy(Player _player, Perk _perk)
    {
        PerkOffer offer = m_rules.offer(_perk);
        return m_rights.run(_player.getUniqueId(), Role.LEADER, faction ->
        {
            if (faction.owns(_perk))
            {
                return Optional.of(Refusal.PERK_OWNED);
            }
            if (faction.level() < offer.level())
            {
                return Optional.of(Refusal.PERK_LEVEL_TOO_LOW);
            }
            return pay(_player, offer.price(), paid ->
            {
                Faction bought = paid.withPerk(_perk)
                        .withFriendlyFire(faction.hasFriendlyFire() && _perk != Perk.FRIENDLY_FIRE);
                m_factions.put(bought);
                m_events.publish(new PerkBoughtEvent(bought, _perk));
                return Optional.empty();
            });
        });
    }

    /**
     * Turn the friendly fire of the faction of the leader on or off, once the perk is bought.
     *
     * @param _player the leader
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> toggleFriendlyFire(Player _player)
    {
        return m_rights.run(_player.getUniqueId(), Role.LEADER, faction -> faction.owns(Perk.FRIENDLY_FIRE)
                ? change(faction, faction.withFriendlyFire(!faction.hasFriendlyFire()))
                : Optional.of(Refusal.PERK_MISSING));
    }

    /**
     * Give another name to the faction of the leader. The treasury pays it.
     *
     * @param _player the leader
     * @param _name   the new name
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> rename(Player _player, String _name)
    {
        return m_rights.run(_player.getUniqueId(), Role.LEADER, faction ->
        {
            Optional<Refusal> refusal = refuseName(faction, _name);
            if (refusal.isPresent())
            {
                return refusal;
            }
            String name = FactionName.parse(_name).orElseThrow().text();
            return pay(_player, m_rules.levelOf(faction).renamePrice(), paid -> change(faction, paid.withName(name)));
        });
    }

    /**
     * Change the color of the faction of the leader, who needs a paid rank.
     *
     * @param _player the leader
     * @param _color  the new color
     * @return why it is refused, or empty if it is done
     */
    public Optional<Refusal> recolor(Player _player, FactionColor _color)
    {
        return m_rights.run(_player.getUniqueId(), Role.LEADER,
                faction -> _player.hasPermission(FactionPermission.COLOR.path())
                        ? change(faction, faction.withColor(_color))
                        : Optional.of(Refusal.COLOR_LOCKED));
    }

    private Optional<Refusal> refuseName(Faction _faction, String _name)
    {
        if (FactionName.keyOf(_name).equals(FactionName.keyOf(_faction.name())))
        {
            return Optional.of(Refusal.NAME_UNCHANGED);
        }
        return m_factions.refuseName(_name);
    }

    private Optional<Refusal> pay(Player _player, int _price, Function<Faction, Optional<Refusal>> _purchase)
    {
        return m_rights.run(_player.getUniqueId(), Role.LEADER, faction -> faction.money() < _price
                ? Optional.of(Refusal.TREASURY_EMPTY)
                : _purchase.apply(faction.withMoney(faction.money() - _price)));
    }

    private Optional<Refusal> put(Faction _faction)
    {
        m_factions.put(_faction);
        return Optional.empty();
    }

    private Optional<Refusal> change(Faction _before, Faction _after)
    {
        m_factions.put(_after);
        m_events.publish(new FactionChangedEvent(_before, _after));
        return Optional.empty();
    }

    private static void requirePositive(int _amount)
    {
        if (_amount <= 0)
        {
            throw new IllegalArgumentException("The amount must be positive: " + _amount);
        }
    }
}
