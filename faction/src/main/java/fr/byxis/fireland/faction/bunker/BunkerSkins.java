package fr.byxis.fireland.faction.bunker;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.Refusal;
import fr.byxis.fireland.faction.Role;
import java.time.Instant;
import java.util.Optional;
import org.bukkit.entity.Player;

/**
 * Changes the look of the bunkers.
 */
public class BunkerSkins
{
    private final Bunkers m_bunkers;
    private final BunkerRules m_rules;
    private final BunkerSites m_sites;
    private final BunkerWorks m_works;
    private final Visits m_visits;

    /**
     * Create the service.
     *
     * @param _bunkers the bunkers
     * @param _rules   how long a look is kept
     * @param _sites   the blocks of the bunkers
     * @param _works   builds the new look
     * @param _visits  who is inside
     */
    public BunkerSkins(Bunkers _bunkers, BunkerRules _rules, BunkerSites _sites, BunkerWorks _works, Visits _visits)
    {
        this.m_bunkers = _bunkers;
        this.m_rules = _rules;
        this.m_sites = _sites;
        this.m_works = _works;
        this.m_visits = _visits;
    }

    /**
     * Get when the look of a bunker can change.
     *
     * @param _bunker the bunker
     * @return the date, or empty if it can change now
     */
    public Optional<Instant> nextChangeOf(Bunker _bunker)
    {
        return Optional.ofNullable(_bunker.skinChangedAt()).map(date -> date.plus(m_rules.skinDelay()))
                .filter(date -> date.isAfter(m_bunkers.now()));
    }

    /**
     * Change the look of the bunker where the leader is.
     *
     * @param _player the leader
     * @param _skin   the look
     * @return why it is refused, or empty if it is done
     */
    public Optional<MessageKey> choose(Player _player, BunkerSkin _skin)
    {
        Optional<Faction> faction = m_visits.ownBunkerOf(_player);
        if (faction.isEmpty())
        {
            return Optional.of(BunkerRefusal.NOT_INSIDE);
        }
        if (faction.get().roleOf(_player.getUniqueId()).orElseThrow() != Role.LEADER)
        {
            return Optional.of(Refusal.NOT_ALLOWED);
        }
        Bunker bunker = m_bunkers.find(faction.get().id()).orElseThrow();
        Optional<MessageKey> refusal = refuse(_player, bunker, _skin);
        if (refusal.isEmpty())
        {
            m_bunkers.put(bunker.withSkin(_skin.id(), m_bunkers.now()));
            m_works.start(bunker.faction());
        }
        return refusal;
    }

    private Optional<MessageKey> refuse(Player _player, Bunker _bunker, BunkerSkin _skin)
    {
        if (m_sites.isClosed(_bunker.faction()))
        {
            return Optional.of(BunkerRefusal.UNDER_WORKS);
        }
        if (_bunker.skin().equals(_skin.id()))
        {
            return Optional.of(BunkerRefusal.SKIN_UNCHANGED);
        }
        if (!_skin.isOwnedBy(_player))
        {
            return Optional.of(BunkerRefusal.SKIN_LOCKED);
        }
        if (!m_sites.has(_skin.id(), _bunker.level()))
        {
            return Optional.of(BunkerRefusal.SKIN_MISSING);
        }
        return nextChangeOf(_bunker).map(date -> BunkerRefusal.SKIN_TOO_SOON);
    }
}
