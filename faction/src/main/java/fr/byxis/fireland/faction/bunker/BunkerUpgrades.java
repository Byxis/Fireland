package fr.byxis.fireland.faction.bunker;

import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.token.Purchase;
import fr.byxis.fireland.economy.token.TokenCashier;
import fr.byxis.fireland.economy.token.Tokens;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Refusal;
import fr.byxis.fireland.faction.Role;
import fr.byxis.fireland.faction.Treasury;
import fr.byxis.fireland.faction.bunker.event.BunkerUpgradedEvent;
import java.util.Optional;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

/**
 * Sells the levels of the bunkers. The leader pays the tokens, then the treasury pays the money, and the level counts at the
 * same moment as the money, so no save can separate them.
 */
public class BunkerUpgrades
{
    private final Factions m_factions;
    private final Bunkers m_bunkers;
    private final BunkerRules m_rules;
    private final BunkerSites m_sites;
    private final BunkerWorks m_works;
    private final Treasury m_treasury;
    private final TokenCashier m_cashier;
    private final Tokens m_tokens;
    private final EventPublisher m_events;

    /**
     * Create the service.
     *
     * @param _factions the factions
     * @param _bunkers  the bunkers
     * @param _rules    the prices
     * @param _sites    the blocks of the bunkers
     * @param _works    builds the new level
     * @param _treasury pays the money
     * @param _cashier  asks for the tokens
     * @param _tokens   gives the tokens back
     * @param _events   announces the new level
     */
    public BunkerUpgrades(Factions _factions, Bunkers _bunkers, BunkerRules _rules, BunkerSites _sites,
            BunkerWorks _works, Treasury _treasury, TokenCashier _cashier, Tokens _tokens, EventPublisher _events)
    {
        this.m_factions = _factions;
        this.m_bunkers = _bunkers;
        this.m_rules = _rules;
        this.m_sites = _sites;
        this.m_works = _works;
        this.m_treasury = _treasury;
        this.m_cashier = _cashier;
        this.m_tokens = _tokens;
        this.m_events = _events;
    }

    /**
     * Tell whether a player can buy the next level now. Only the tokens are not checked, because the database decides.
     *
     * @param _player the player
     * @return why it is refused, or empty if it can be bought
     */
    public Optional<MessageKey> refuse(Player _player)
    {
        Optional<Faction> found = m_factions.factionOf(_player.getUniqueId());
        if (found.isEmpty())
        {
            return Optional.of(Refusal.NO_FACTION);
        }
        Faction faction = found.get();
        if (faction.roleOf(_player.getUniqueId()).orElseThrow() != Role.LEADER)
        {
            return Optional.of(Refusal.NOT_ALLOWED);
        }
        Optional<Bunker> bunker = m_bunkers.find(faction.id());
        if (bunker.isEmpty())
        {
            return Optional.of(BunkerRefusal.NO_BUNKER);
        }
        if (m_sites.isClosed(faction.id()))
        {
            return Optional.of(BunkerRefusal.UNDER_WORKS);
        }
        Optional<BunkerLevel> next = m_rules.nextLevelOf(bunker.get());
        if (next.isEmpty())
        {
            return Optional.of(BunkerRefusal.LAST_LEVEL);
        }
        if (faction.level() < next.get().factionLevel())
        {
            return Optional.of(BunkerRefusal.FACTION_LEVEL_TOO_LOW);
        }
        return faction.money() < next.get().money() ? Optional.of(Refusal.TREASURY_EMPTY) : Optional.empty();
    }

    /**
     * Give any level to a bunker, higher or lower. Nobody pays, and the level of the faction does not matter.
     *
     * @param _faction the faction
     * @param _level   the new level
     * @return why it is refused, or empty if the works start
     */
    public Optional<MessageKey> setLevel(Faction _faction, int _level)
    {
        if (m_bunkers.find(_faction.id()).isEmpty())
        {
            return Optional.of(BunkerRefusal.NO_BUNKER);
        }
        if (m_sites.isClosed(_faction.id()))
        {
            return Optional.of(BunkerRefusal.UNDER_WORKS);
        }
        if (_level < 1 || _level > m_rules.lastLevel().number())
        {
            return Optional.of(Refusal.LEVEL_UNKNOWN);
        }
        build(_faction.id(), _level);
        return Optional.empty();
    }

    /**
     * Buy the next level.
     *
     * @param _player    the leader
     * @param _onRefusal receives why it is refused, unless the tokens are missing, which the cashier says itself
     */
    public void upgrade(Player _player, Consumer<MessageKey> _onRefusal)
    {
        Optional<MessageKey> refusal = refuse(_player);
        if (refusal.isPresent())
        {
            _onRefusal.accept(refusal.get());
            return;
        }
        int faction = m_factions.factionOf(_player.getUniqueId()).orElseThrow().id();
        BunkerLevel next = m_rules.nextLevelOf(m_bunkers.find(faction).orElseThrow()).orElseThrow();
        if (next.tokens() == 0)
        {
            deliver(faction, next).ifPresent(_onRefusal);
            return;
        }
        m_sites.close(faction);
        m_cashier.charge(_player,
                Purchase.of(next.tokens(), Reason.BUNKER, String.valueOf(next.number())).savedWithWorld(), invoice ->
                deliver(faction, next).ifPresent(reason ->
                {
                    m_sites.reopen(faction);
                    m_tokens.refund(_player.getUniqueId(), next.tokens(), invoice.number());
                    _onRefusal.accept(reason);
                }), () -> m_sites.reopen(faction));
    }

    private Optional<Refusal> deliver(int _faction, BunkerLevel _level)
    {
        Optional<Refusal> refusal = m_treasury.spend(_faction, _level.money());
        if (refusal.isEmpty())
        {
            build(_faction, _level.number());
        }
        return refusal;
    }

    private void build(int _faction, int _level)
    {
        m_bunkers.put(m_bunkers.find(_faction).orElseThrow().withLevel(_level, m_rules, m_bunkers.now()));
        m_works.start(_faction);
        m_events.publish(new BunkerUpgradedEvent(m_factions.find(_faction).orElseThrow(), _level));
    }
}
