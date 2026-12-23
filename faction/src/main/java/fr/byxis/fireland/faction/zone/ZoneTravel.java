package fr.byxis.fireland.faction.zone;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.common.travel.Travels;
import fr.byxis.fireland.common.travel.Trip;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.wallet.Wallet;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Perk;
import fr.byxis.fireland.faction.Refusal;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * The teleport of a member to a zone of their faction. The player pays on arrival, in the same tick as the teleport.
 */
class ZoneTravel
{
    private final ZoneFile m_file;
    private final Zones m_zones;
    private final Factions m_factions;
    private final Wallet m_wallet;
    private final Travels m_travels;
    private final Predicate<Player> m_isFree;
    private final Messages m_messages;
    private final Clock m_clock;
    private final Map<UUID, Instant> m_arrivals = new HashMap<>();

    /**
     * Create the teleport.
     *
     * @param _file     the zones
     * @param _zones    who holds them
     * @param _factions the factions
     * @param _wallet   the pocket money
     * @param _travels  the players who wait to leave
     * @param _isFree   tells whether a player can leave: not in combat and not infected
     * @param _messages the texts
     * @param _clock    the current date
     */
    ZoneTravel(ZoneFile _file, Zones _zones, Factions _factions, Wallet _wallet, Travels _travels,
            Predicate<Player> _isFree, Messages _messages, Clock _clock)
    {
        this.m_file = _file;
        this.m_zones = _zones;
        this.m_factions = _factions;
        this.m_wallet = _wallet;
        this.m_travels = _travels;
        this.m_isFree = _isFree;
        this.m_messages = _messages;
        this.m_clock = _clock;
    }

    /**
     * Start the teleport, or tell the player why it is refused.
     *
     * @param _player the player
     * @param _zone   the zone
     */
    void start(Player _player, Zone _zone)
    {
        BigDecimal price = BigDecimal.valueOf(_zone.value(ZoneValue.TRAVEL_PRICE));
        arrivalOf(_zone).ifPresentOrElse(arrival -> m_travels.start(_player, new Trip(arrival,
                m_file.settings().travelSeconds(), () -> isAllowed(_player, _zone.id(), price), () ->
                {
                    m_wallet.pay(_player, price, Reason.TRAVEL);
                    m_arrivals.put(_player.getUniqueId(), m_clock.instant());
                })), () -> m_messages.error(_player, ZoneMessage.TRAVEL_NO_ARRIVAL));
    }

    private static Optional<Location> arrivalOf(Zone _zone)
    {
        return _zone.arrival().flatMap(Place::location);
    }

    private boolean isAllowed(Player _player, String _zone, BigDecimal _price)
    {
        Optional<MessageKey> refusal = refuse(_player, _zone, _price);
        refusal.ifPresent(reason -> m_messages.error(_player, reason,
                number("minutes", Math.ceilDiv(waitOf(_player).toSeconds(), Duration.ofMinutes(1).toSeconds()))));
        return refusal.isEmpty();
    }

    private Optional<MessageKey> refuse(Player _player, String _zone, BigDecimal _price)
    {
        Optional<Faction> owner = m_factions.factionOf(_player.getUniqueId()).filter(faction ->
                m_zones.ownerOf(_zone).filter(held -> held.faction() == faction.id()).isPresent());
        if (owner.isEmpty())
        {
            return Optional.of(ZoneMessage.TRAVEL_NOT_OWNED);
        }
        if (!owner.get().owns(Perk.ZONE_TELEPORT))
        {
            return Optional.of(Refusal.PERK_MISSING);
        }
        if (!m_isFree.test(_player))
        {
            return Optional.of(ZoneMessage.TRAVEL_BUSY);
        }
        if (waitOf(_player).isPositive())
        {
            return Optional.of(ZoneMessage.TRAVEL_COOLDOWN);
        }
        return m_wallet.balance(_player).compareTo(_price) < 0 ? Optional.of(Refusal.POCKET_EMPTY) : Optional.empty();
    }

    private Duration waitOf(Player _player)
    {
        Instant now = m_clock.instant();
        m_arrivals.values().removeIf(arrival -> !now.isBefore(arrival.plus(m_file.settings().cooldown())));
        return Optional.ofNullable(m_arrivals.get(_player.getUniqueId()))
                .map(arrival -> Duration.between(now, arrival.plus(m_file.settings().cooldown()))).orElse(Duration.ZERO);
    }
}
