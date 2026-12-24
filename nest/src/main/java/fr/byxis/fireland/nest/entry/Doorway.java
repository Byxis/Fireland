package fr.byxis.fireland.nest.entry;

import fr.byxis.fireland.common.travel.Travels;
import fr.byxis.fireland.common.travel.Trip;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.nest.NestLinks;
import fr.byxis.fireland.nest.NestPermission;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.expedition.Expedition;
import fr.byxis.fireland.nest.expedition.ExpeditionService;
import fr.byxis.fireland.nest.expedition.NestWorld;
import fr.byxis.fireland.nest.reward.Completion;
import fr.byxis.fireland.nest.reward.Rewards;
import java.time.Instant;
import java.time.InstantSource;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * The way into a nest: the frame at its entrance, for the leader and for the invited players. The rules are checked at the
 * click, during the wait, and one last time just before the teleport.
 */
public class Doorway
{
    private static final int SECONDS = 10;

    private final ExpeditionService m_expeditions;
    private final EntryRules m_rules;
    private final NestWorld m_world;
    private final Travels m_travels;
    private final Rewards m_rewards;
    private final ItemCatalog m_items;
    private final NestLinks m_links;
    private final EntryMessages m_messages;
    private final InstantSource m_clock;

    /**
     * Create the service.
     *
     * @param _expeditions the groups
     * @param _rules       who may enter
     * @param _world       the world of the nests
     * @param _travels     the teleports of the whole plugin
     * @param _rewards     what the players already did
     * @param _items       recognizes the items of the conditions
     * @param _links       what the other modules know about a player
     * @param _messages    explains the refusals
     * @param _clock       the current time
     */
    public Doorway(ExpeditionService _expeditions, EntryRules _rules, NestWorld _world, Travels _travels,
            Rewards _rewards, ItemCatalog _items, NestLinks _links, EntryMessages _messages, InstantSource _clock)
    {
        this.m_expeditions = _expeditions;
        this.m_rules = _rules;
        this.m_world = _world;
        this.m_travels = _travels;
        this.m_rewards = _rewards;
        this.m_items = _items;
        this.m_links = _links;
        this.m_messages = _messages;
        this.m_clock = _clock;
    }

    /**
     * Bring a player who clicked the frame into a nest, after the wait. An invited player joins the group that is inside, and
     * any other player leads a new one if the nest is free.
     *
     * @param _player the player
     * @param _nest   the nest
     */
    public void enter(Player _player, Nest _nest)
    {
        Optional<Expedition> host = m_expeditions.in(_nest.id()).filter(group -> group.isInvited(_player.getUniqueId()));
        if (host.isPresent())
        {
            Expedition group = host.get();
            travel(_player, group.nest(), () -> refuseGuest(_player, group), () -> m_expeditions.join(_player, group));
        }
        else
        {
            travel(_player, _nest, () -> refuseLeader(_player, _nest), () -> m_expeditions.open(_player, _nest));
        }
    }

    /**
     * Invite a player, who then comes through the frame. The leader and the guest both learn why it is refused.
     *
     * @param _leader the leader of the group
     * @param _guest  the player
     * @param _group  the group
     */
    public void invite(Player _leader, Player _guest, Expedition _group)
    {
        Optional<Refusal> refusal = refuseGuest(_guest, _group);
        if (refusal.isPresent())
        {
            m_messages.refuse(_guest, refusal.get());
            m_messages.explain(_leader, _guest, refusal.get());
        }
        else if (m_expeditions.invite(_guest, _group))
        {
            m_messages.invite(_leader, _guest, _group.nest());
        }
        else
        {
            m_messages.alreadyInvited(_leader, _guest);
        }
    }

    /**
     * Bring a player into a nest at once, without the rules of faction, permission and waiting. The player leads the group if
     * there is none, and arrives beside the leader if the group has already left the hall.
     *
     * @param _player the player
     * @param _nest   the nest
     * @return why it is impossible, or empty if the player is inside
     */
    public Optional<Refusal> force(Player _player, Nest _nest)
    {
        if (m_expeditions.of(_player.getUniqueId()).isPresent())
        {
            return Optional.of(Refusal.Reason.ALREADY_INSIDE);
        }
        Optional<Expedition> group = m_expeditions.in(_nest.id());
        if (group.filter(Expedition::isFull).isPresent())
        {
            return Optional.of(Refusal.Reason.FULL);
        }
        _player.teleport(group.flatMap(Doorway::leaderAfterStart).orElseGet(() -> m_world.hallOf(_nest)));
        return group.map(joined -> m_expeditions.forceJoin(_player, joined))
                .orElseGet(() -> m_expeditions.open(_player, _nest));
    }

    private static Optional<Location> leaderAfterStart(Expedition _group)
    {
        return _group.leader().filter(leader -> _group.state() != Expedition.State.HALL).map(Bukkit::getPlayer)
                .map(Player::getLocation);
    }

    private void travel(Player _player, Nest _nest, Supplier<Optional<Refusal>> _refusal, Runnable _onArrival)
    {
        m_travels.start(_player, new Trip(m_world.hallOf(_nest), SECONDS, () ->
        {
            Optional<Refusal> refusal = _refusal.get();
            refusal.ifPresent(reason -> m_messages.refuse(_player, reason));
            return refusal.isEmpty();
        }, _onArrival));
    }

    private Optional<Refusal> refuseLeader(Player _player, Nest _nest)
    {
        if (m_expeditions.in(_nest.id()).isPresent())
        {
            return Optional.of(Refusal.Reason.OCCUPIED);
        }
        return m_rules.refuseLeader(_nest, visitor(_player, _nest), m_clock.instant());
    }

    private Optional<Refusal> refuseGuest(Player _player, Expedition _group)
    {
        Optional<Refusal> refusal = m_expeditions.refuseGuest(_group);
        Optional<UUID> leader = _group.leader();
        return refusal.isPresent() || leader.isEmpty() ? refusal
                : m_rules.refuseGuest(_group.nest(), visitor(_player, _group.nest()), leader.get(), m_clock.instant());
    }

    private Visitor visitor(Player _player, Nest _nest)
    {
        UUID uuid = _player.getUniqueId();
        Instant lastSuccess = m_rewards.completionsOf(uuid).in(_nest.id()).map(Completion::lastSuccess).orElse(null);
        return new Visitor(m_links.factionOf().apply(uuid), _player.hasPermission(NestPermission.accessTo(_nest.id())),
                m_links.isFighting().test(_player), m_expeditions.of(uuid).isPresent(),
                m_links.levelOf().applyAsInt(_player), item -> has(_player, item), lastSuccess);
    }

    private boolean has(Player _player, String _item)
    {
        return Arrays.stream(_player.getInventory().getContents()).filter(Objects::nonNull)
                .anyMatch(slot -> m_items.contains(_item) ? m_items.identify(slot).filter(_item::equals).isPresent()
                        : slot.getType().name().equals(_item));
    }
}
