package fr.byxis.fireland.faction.bunker;

import fr.byxis.fireland.common.place.Place;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Refusal;
import fr.byxis.fireland.faction.Role;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Who is in each bunker, who is invited, and where everyone goes back. An invitation is valid as long as the person who sent
 * it is inside. Call it on the main thread.
 */
public class Visits
{
    private final Factions m_factions;
    private final Bunkers m_bunkers;
    private final BunkerRules m_rules;
    private final BunkerSites m_sites;
    private final BunkerAccess m_access;
    private final FactionTexts m_texts;
    private final Map<UUID, Visit> m_inside = new HashMap<>();
    private final Map<UUID, Map<Integer, UUID>> m_hosts = new HashMap<>();
    private final Map<UUID, Place> m_returns = new HashMap<>();
    private final Unsaved<UUID, Place> m_unsaved = new Unsaved<>();

    /**
     * Create the visits.
     *
     * @param _factions the factions
     * @param _bunkers  the bunkers
     * @param _rules    the level that a faction needs
     * @param _sites    the blocks of the bunkers
     * @param _access   what the rest of the game knows about a player
     * @param _texts    the texts
     */
    public Visits(Factions _factions, Bunkers _bunkers, BunkerRules _rules, BunkerSites _sites, BunkerAccess _access,
            FactionTexts _texts)
    {
        this.m_factions = _factions;
        this.m_bunkers = _bunkers;
        this.m_rules = _rules;
        this.m_sites = _sites;
        this.m_access = _access;
        this.m_texts = _texts;
    }

    /**
     * Receive where the players who were inside go back.
     *
     * @param _returns the stored places
     */
    void load(Map<UUID, Place> _returns)
    {
        m_returns.putAll(_returns);
    }

    /**
     * Enter the bunker of the faction of a player. It is created at the first visit.
     *
     * @param _player the member
     * @return why it is refused, or empty if the player is inside
     */
    public Optional<MessageKey> enter(Player _player)
    {
        Optional<Faction> faction = m_factions.factionOf(_player.getUniqueId());
        if (faction.isEmpty())
        {
            return Optional.of(Refusal.NO_FACTION);
        }
        return refuseEntry(_player, faction.get()).or(() -> goIn(_player, faction.get(), null));
    }

    /**
     * Enter the bunker of another faction. The staff needs neither an invitation nor a safe zone.
     *
     * @param _player  the visitor
     * @param _faction the faction that owns the bunker
     * @return why it is refused, or empty if the player is inside
     */
    public Optional<MessageKey> join(Player _player, Faction _faction)
    {
        if (_faction.members().containsKey(_player.getUniqueId()))
        {
            return enter(_player);
        }
        if (_player.hasPermission(BunkerPermission.MANAGE.path()))
        {
            return refuseSite(_player, _faction).or(() -> goIn(_player, _faction, null));
        }
        UUID host = m_hosts.getOrDefault(_player.getUniqueId(), Map.of()).get(_faction.id());
        return host == null
                ? Optional.of(BunkerRefusal.NOT_INVITED)
                : refuseEntry(_player, _faction).or(() -> goIn(_player, _faction, host));
    }

    /**
     * Invite a player into the bunker where the host is.
     *
     * @param _host   the moderator or the leader who invites
     * @param _target the visitor
     * @return why it is refused, or empty if it is done
     */
    public Optional<MessageKey> invite(Player _host, Player _target)
    {
        Optional<Faction> faction = ownBunkerOf(_host);
        if (faction.isEmpty())
        {
            return Optional.of(BunkerRefusal.NOT_INSIDE);
        }
        if (!faction.get().roleOf(_host.getUniqueId()).orElseThrow().isAtLeast(Role.MODERATOR))
        {
            return Optional.of(Refusal.NOT_ALLOWED);
        }
        return addInvitation(faction.get(), _target, _host.getUniqueId());
    }

    /**
     * Invite a player for the staff. No member must be inside, so the invited player is their own host: the invitation ends
     * with their visit.
     *
     * @param _faction the faction that owns the bunker
     * @param _target  the visitor
     * @return why it is refused, or empty if it is done
     */
    public Optional<MessageKey> inviteForStaff(Faction _faction, Player _target)
    {
        if (m_bunkers.find(_faction.id()).isEmpty())
        {
            return Optional.of(BunkerRefusal.NO_BUNKER);
        }
        return addInvitation(_faction, _target, _target.getUniqueId());
    }

    private Optional<MessageKey> addInvitation(Faction _faction, Player _target, UUID _host)
    {
        if (_faction.members().containsKey(_target.getUniqueId()))
        {
            return Optional.of(BunkerRefusal.TARGET_IS_MEMBER);
        }
        m_hosts.computeIfAbsent(_target.getUniqueId(), player -> new HashMap<>()).put(_faction.id(), _host);
        return Optional.empty();
    }

    /**
     * Get the bunkers that a player can visit.
     *
     * @param _player the player
     * @return the factions that invite the player
     */
    public List<Faction> invitationsOf(Player _player)
    {
        return m_hosts.getOrDefault(_player.getUniqueId(), Map.of()).keySet().stream()
                .flatMap(faction -> m_factions.find(faction).stream()).toList();
    }

    /**
     * Go back to where the player was before the bunker. The visitors that they invited go back too.
     *
     * @param _player the player
     * @return why it is refused, or empty if it is done
     */
    public Optional<MessageKey> leave(Player _player)
    {
        if (visitOf(_player).isEmpty())
        {
            return Optional.of(BunkerRefusal.NOT_INSIDE);
        }
        end(_player);
        goBack(_player);
        return Optional.empty();
    }

    /**
     * Take everyone out of a bunker.
     *
     * @param _faction the number of the faction that owns it
     */
    void expelAll(int _faction)
    {
        inside(_faction).forEach(this::leave);
    }

    /**
     * End the visit of a player who disconnects. They go back when they return, so the place is kept.
     *
     * @param _player the player
     */
    public void disconnect(Player _player)
    {
        if (m_inside.containsKey(_player.getUniqueId()))
        {
            end(_player);
        }
        m_hosts.remove(_player.getUniqueId());
    }

    /**
     * Take a player who comes back out of the bunker where they disconnected.
     *
     * @param _player the player
     */
    public void reconnect(Player _player)
    {
        if (isInBunkerWorld(_player))
        {
            if (m_returns.containsKey(_player.getUniqueId()))
            {
                goBack(_player);
            }
        }
        else
        {
            forgetReturn(_player.getUniqueId());
        }
    }

    /**
     * End the visit of a player who left the world of the bunkers by another way, such as a death or a command.
     *
     * @param _player the player
     */
    public void checkWorld(Player _player)
    {
        if (!isInBunkerWorld(_player))
        {
            if (m_inside.containsKey(_player.getUniqueId()))
            {
                end(_player);
            }
            forgetReturn(_player.getUniqueId());
        }
    }

    /**
     * Get the bunker where a player is.
     *
     * @param _player the player
     * @return the visit, or empty if the player is not in a bunker
     */
    public Optional<Visit> visitOf(Player _player)
    {
        return Optional.ofNullable(m_inside.get(_player.getUniqueId()));
    }

    /**
     * Find where a visitor goes back to when they leave.
     *
     * @param _player the player
     * @return the place, or empty if the player is not in a bunker
     */
    public Optional<Location> exitOf(Player _player)
    {
        return visitOf(_player).map(visit -> returnOf(_player));
    }

    /**
     * Get the faction of a player who is in the bunker of this faction.
     *
     * @param _player the player
     * @return the faction, or empty for a visitor or for a player who is not inside
     */
    public Optional<Faction> ownBunkerOf(Player _player)
    {
        return m_factions.factionOf(_player.getUniqueId())
                .filter(faction -> visitOf(_player).filter(visit -> visit.faction() == faction.id()).isPresent());
    }

    /**
     * Get the bunker where a player is, if they can use its chests and its machines.
     *
     * @param _player the player
     * @return the bunker for a member and for the staff, or empty for a visitor or for a player who is not inside
     */
    public Optional<Bunker> usableBunkerOf(Player _player)
    {
        return visitOf(_player)
                .filter(visit -> ownBunkerOf(_player).isPresent() || _player.hasPermission(BunkerPermission.MANAGE.path()))
                .flatMap(visit -> m_bunkers.find(visit.faction()));
    }

    /**
     * Get who is in a bunker.
     *
     * @param _faction the number of the faction that owns it
     * @return the players
     */
    public List<Player> inside(int _faction)
    {
        return m_inside.entrySet().stream().filter(visit -> visit.getValue().faction() == _faction)
                .map(visit -> Bukkit.getPlayer(visit.getKey())).filter(Objects::nonNull).toList();
    }

    /**
     * Tell something to everyone in a bunker.
     *
     * @param _faction the number of the faction that owns it
     * @param _key     the text
     * @param _values  the values of the text
     */
    void tell(int _faction, MessageKey _key, TagResolver... _values)
    {
        inside(_faction).forEach(player -> m_texts.messages().info(player, _key, _values));
    }

    /**
     * Get the places that must be saved.
     *
     * @return the changes
     */
    Unsaved<UUID, Place> unsaved()
    {
        return m_unsaved;
    }

    private Optional<MessageKey> refuseEntry(Player _player, Faction _faction)
    {
        Optional<MessageKey> refusal = refuseSite(_player, _faction);
        if (refusal.isPresent())
        {
            return refusal;
        }
        if (_faction.level() < m_rules.factionLevel())
        {
            return Optional.of(BunkerRefusal.FACTION_LEVEL_TOO_LOW);
        }
        if (!m_access.isSafe().test(_player))
        {
            return Optional.of(BunkerRefusal.NOT_SAFE);
        }
        return m_access.isFighting().test(_player) ? Optional.of(BunkerRefusal.IN_COMBAT) : Optional.empty();
    }

    private Optional<MessageKey> refuseSite(Player _player, Faction _faction)
    {
        if (visitOf(_player).isPresent())
        {
            return Optional.of(BunkerRefusal.ALREADY_INSIDE);
        }
        return m_sites.isClosed(_faction.id()) ? Optional.of(BunkerRefusal.UNDER_WORKS) : Optional.empty();
    }

    private Optional<MessageKey> goIn(Player _player, Faction _faction, @Nullable UUID _host)
    {
        boolean isMember = _faction.members().containsKey(_player.getUniqueId());
        Optional<Bunker> bunker = isMember
                ? Optional.of(m_bunkers.findOrCreate(_faction.id()))
                : m_bunkers.find(_faction.id());
        if (bunker.isEmpty())
        {
            return Optional.of(BunkerRefusal.NO_BUNKER);
        }
        Optional<Location> entrance = m_sites.entranceOf(bunker.get());
        if (entrance.isEmpty())
        {
            return Optional.of(BunkerRefusal.NOT_BUILT);
        }
        Place place = Place.of(_player.getLocation());
        _player.leaveVehicle();
        if (!_player.teleport(entrance.get()))
        {
            return Optional.of(BunkerRefusal.UNAVAILABLE);
        }
        tell(_faction.id(), BunkerMessage.SOMEONE_ENTERED, m_texts.player(_player.getUniqueId()));
        m_inside.put(_player.getUniqueId(), new Visit(_faction.id(), _host));
        m_returns.put(_player.getUniqueId(), place);
        m_unsaved.put(_player.getUniqueId(), place);
        m_texts.messages().info(_player, BunkerMessage.ENTERED, FactionTexts.faction(_faction));
        return Optional.empty();
    }

    private void end(Player _player)
    {
        UUID uuid = _player.getUniqueId();
        int faction = m_inside.remove(uuid).faction();
        m_texts.messages().info(_player, BunkerMessage.LEFT);
        tell(faction, BunkerMessage.SOMEONE_LEFT, m_texts.player(uuid));
        m_hosts.values().forEach(hosts -> hosts.values().removeIf(uuid::equals));
        inside(faction).stream().filter(visitor -> uuid.equals(m_inside.get(visitor.getUniqueId()).host()))
                .filter(visitor -> ownBunkerOf(visitor).isEmpty()).collect(Collectors.toList()).forEach(this::leave);
    }

    private void goBack(Player _player)
    {
        _player.leaveVehicle();
        if (_player.isDead() || _player.teleport(returnOf(_player)))
        {
            forgetReturn(_player.getUniqueId());
        }
    }

    private Location returnOf(Player _player)
    {
        return Optional.ofNullable(m_returns.get(_player.getUniqueId())).flatMap(Place::find)
                .orElseGet(() -> Bukkit.getWorlds().getFirst().getSpawnLocation());
    }

    private void forgetReturn(UUID _player)
    {
        if (m_returns.remove(_player) != null)
        {
            m_unsaved.remove(_player);
        }
    }

    private boolean isInBunkerWorld(Player _player)
    {
        return _player.getWorld().getName().equals(m_rules.world());
    }
}
