package fr.byxis.fireland.world.respawn;

import fr.byxis.fireland.common.place.Place;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.world.SafeZoneSettings;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * Where the players come back to: the last safe zone visited, or the base of their nation.
 */
public class RespawnPoints
{
    private final SafeZoneSettings m_settings;
    private final SessionStore<Journey> m_journeys;
    private final Function<Player, Side> m_sides;
    private final IntUnaryOperator m_dice;

    /**
     * Create the service.
     *
     * @param _settings the places
     * @param _journeys the journeys of the connected players
     * @param _sides    gives the nation of a player
     * @param _dice     gives a random number from 0 to the given one, without it
     */
    public RespawnPoints(SafeZoneSettings _settings, SessionStore<Journey> _journeys, Function<Player, Side> _sides,
                         IntUnaryOperator _dice)
    {
        this.m_settings = _settings;
        this.m_journeys = _journeys;
        this.m_sides = _sides;
        this.m_dice = _dice;
    }

    /**
     * Get the place where a player comes back to life.
     *
     * @param _player the player
     * @return the last safe zone visited if it still exists and does not belong to the enemy, otherwise the base of the
     *         nation. If its world is not loaded, the start of the main world
     */
    public Location of(Player _player)
    {
        Side side = m_sides.apply(_player);
        return m_journeys.find(_player.getUniqueId())
                .map(Journey::lastSafeZone)
                .map(m_settings.arrivals()::get)
                .filter(arrival -> side.canEnter(arrival.owner()))
                .map(Arrival::place)
                .flatMap(Place::find)
                .orElseGet(() -> baseOf(side));
    }

    /**
     * Draw a safe zone that belongs to no nation, for a player who starts the adventure.
     *
     * @param _player the player
     * @return the arrival in this zone, or the base of the player if there is no such zone
     */
    public Location draw(Player _player)
    {
        List<Location> arrivals = m_settings.arrivals().values().stream()
                .filter(arrival -> arrival.owner() == Side.NEUTRAL)
                .map(Arrival::place)
                .map(Place::find)
                .flatMap(Optional::stream)
                .toList();
        return arrivals.isEmpty() ? baseOf(m_sides.apply(_player)) : arrivals.get(m_dice.applyAsInt(arrivals.size()));
    }

    private Location baseOf(Side _side)
    {
        return m_settings.bases().get(_side).find().orElseGet(() -> Bukkit.getWorlds().getFirst().getSpawnLocation());
    }
}
