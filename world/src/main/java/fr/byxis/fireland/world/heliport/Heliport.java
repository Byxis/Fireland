package fr.byxis.fireland.world.heliport;

import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.common.travel.Trip;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.wallet.Wallet;
import fr.byxis.fireland.world.WorldLinks;
import fr.byxis.fireland.world.WorldMessage;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * Sends the players to a destination, for money. It is free and immediate in creative and spectator mode.
 */
public class Heliport
{
    private final int m_seconds;
    private final Wallet m_wallet;
    private final WorldLinks m_links;
    private final Messages m_messages;
    private final Logger m_logger;

    /**
     * Create the service.
     *
     * @param _seconds  how long a player waits before they leave
     * @param _wallet   the pocket money of the players
     * @param _links    gives the travels, the fights and the infected players
     * @param _messages the texts
     * @param _logger   where a travel that could not be paid is written
     */
    public Heliport(int _seconds, Wallet _wallet, WorldLinks _links, Messages _messages, Logger _logger)
    {
        this.m_seconds = _seconds;
        this.m_wallet = _wallet;
        this.m_links = _links;
        this.m_messages = _messages;
        this.m_logger = _logger;
    }

    /**
     * Start the travel of a player, or tell them why they cannot leave. Call it on the main thread.
     *
     * @param _player      who leaves
     * @param _destination where they go
     */
    public void leave(Player _player, Destination _destination)
    {
        Optional<Location> arrival = _destination.place().find();
        if (arrival.isEmpty())
        {
            m_messages.error(_player, WorldMessage.HELIPORT_CLOSED);
            return;
        }
        BigDecimal price = BigDecimal.valueOf(_destination.price());
        m_links.travels().start(_player, new Trip(arrival.get(), m_seconds, () -> canLeave(_player, price),
                () -> pay(_player, price)));
    }

    private boolean canLeave(Player _player, BigDecimal _price)
    {
        Optional<WorldMessage> refusal = isFree(_player) ? Optional.empty() : findRefusal(_player, _price);
        refusal.ifPresent(reason -> m_messages.error(_player, reason));
        return refusal.isEmpty();
    }

    private Optional<WorldMessage> findRefusal(Player _player, BigDecimal _price)
    {
        if (m_links.isInCombat().test(_player))
        {
            return Optional.of(WorldMessage.HELIPORT_IN_COMBAT);
        }
        if (m_links.isInfected().test(_player))
        {
            return Optional.of(WorldMessage.HELIPORT_INFECTED);
        }
        return m_wallet.balance(_player).compareTo(_price) < 0
                ? Optional.of(WorldMessage.HELIPORT_NOT_ENOUGH_MONEY)
                : Optional.empty();
    }

    private void pay(Player _player, BigDecimal _price)
    {
        if (isFree(_player))
        {
            return;
        }
        if (m_wallet.pay(_player, _price, Reason.TRAVEL))
        {
            m_messages.info(_player, WorldMessage.HELIPORT_PAID, Placeholders.money("price", _price));
        }
        else
        {
            m_logger.log(Level.WARNING, "{0} traveled with the heliport, but could not pay {1}",
                    new Object[] {_player.getName(), _price});
        }
    }

    private static boolean isFree(Player _player)
    {
        return _player.getGameMode().isInvulnerable();
    }
}
