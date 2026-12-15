package fr.byxis.fireland.analytics.listener;

import fr.byxis.fireland.analytics.fact.FactPosition;
import fr.byxis.fireland.analytics.fact.PlayerFactType;
import fr.byxis.fireland.analytics.fact.PlayerFacts;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.function.DoubleSupplier;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * Record at regular times where the players are, and how the server is doing. Use it on the main thread.
 */
public class Samplers
{
    private final PlayerFacts m_facts;
    private final DoubleSupplier m_ticksPerSecond;

    /**
     * Create the samplers.
     *
     * @param _facts          where the facts are recorded
     * @param _ticksPerSecond gives the ticks per second of the last minute
     */
    public Samplers(PlayerFacts _facts, DoubleSupplier _ticksPerSecond)
    {
        this.m_facts = _facts;
        this.m_ticksPerSecond = _ticksPerSecond;
    }

    /**
     * Record the place of each player who plays. The staff in creative or spectator mode is left out.
     *
     * @param _players the connected players
     */
    public void recordPresence(Collection<? extends Player> _players)
    {
        _players.stream()
                .filter(player -> player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE)
                .forEach(player -> m_facts.record(PlayerFactType.PRESENCE, player, null));
    }

    /**
     * Record how many players are connected, and the ticks per second.
     *
     * @param _players the connected players
     * @param _spawn   the place of these facts, which is the spawn of the main world
     */
    public void recordServer(Collection<? extends Player> _players, Location _spawn)
    {
        FactPosition position = FactPosition.of(_spawn);
        m_facts.record(PlayerFactType.SERVER_PLAYERS, PlayerFacts.SERVER, position, null,
                BigDecimal.valueOf(_players.size()));
        m_facts.record(PlayerFactType.SERVER_TPS, PlayerFacts.SERVER, position, null,
                BigDecimal.valueOf(m_ticksPerSecond.getAsDouble()).setScale(2, RoundingMode.HALF_UP));
    }
}
