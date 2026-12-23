package fr.byxis.fireland.economy.unlock;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.EconomyMessage;
import fr.byxis.fireland.economy.task.Background;
import fr.byxis.fireland.economy.token.Purchase;
import fr.byxis.fireland.economy.token.TokenCashier;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.entity.Player;

/**
 * Sell permissions for tokens. What is bought is written before the payment and forgotten once it is given, so a crash
 * between the two only delays it until the next start. Call every method on the main thread.
 */
public class Unlocks
{
    private static final Runnable NOTHING = () ->
    {
    };

    private final UnlockRepository m_repository;
    private final Background m_background;
    private final TokenCashier m_cashier;
    private final BiFunction<UUID, String, CompletableFuture<Void>> m_giver;
    private final Messages m_messages;
    private final Logger m_logger;
    private final Set<UUID> m_waiting = new HashSet<>();

    /**
     * Create the service.
     *
     * @param _repository reads and writes the permissions to give
     * @param _background runs what uses the database, one task after the other
     * @param _cashier    receives the payments
     * @param _giver      gives a permission to a player, connected or not, and completes once it is stored. Giving it twice
     *                    must change nothing
     * @param _messages   the texts
     * @param _logger     where the failures are written
     */
    public Unlocks(UnlockRepository _repository, Background _background, TokenCashier _cashier,
            BiFunction<UUID, String, CompletableFuture<Void>> _giver, Messages _messages, Logger _logger)
    {
        this.m_repository = _repository;
        this.m_background = _background;
        this.m_cashier = _cashier;
        this.m_giver = _giver;
        this.m_messages = _messages;
        this.m_logger = _logger;
    }

    /**
     * Give what a crash prevented. This blocks, so call it when the server starts, before the first player joins.
     */
    public void load()
    {
        m_repository.takePaid().forEach(unlock ->
        {
            m_logger.log(Level.WARNING, "The server stopped before this purchase was given, so it is given now: {0}", unlock);
            give(unlock, NOTHING, NOTHING);
        });
    }

    /**
     * Sell a permission. It is ignored if the player waits for another purchase.
     *
     * @param _player     the player, who must not have the permission yet
     * @param _purchase   what the player pays
     * @param _permission what the player receives
     * @param _onGiven    runs once the player has it
     */
    public void sell(Player _player, Purchase _purchase, String _permission, Runnable _onGiven)
    {
        UUID uuid = _player.getUniqueId();
        if (m_waiting.contains(uuid))
        {
            return;
        }
        Unlock unlock = new Unlock("unlock:" + UUID.randomUUID(), uuid, _permission);
        m_background.run(() -> m_repository.insert(unlock), NOTHING, NOTHING);
        m_cashier.charge(_player, _purchase.groupedAs(unlock.operation()), invoice ->
        {
            m_messages.success(_player, EconomyMessage.TOKENS_PAID, number("amount", _purchase.price()),
                    number("number", invoice.number()));
            m_waiting.add(uuid);
            give(unlock, _onGiven, () -> m_messages.error(_player, EconomyMessage.TOKENS_LATE));
        });
    }

    private void give(Unlock _unlock, Runnable _onGiven, Runnable _onLate)
    {
        m_giver.apply(_unlock.player(), _unlock.permission()).whenComplete((done, error) ->
                m_background.run(() -> forget(_unlock, error), isGiven ->
                {
                    m_waiting.remove(_unlock.player());
                    (isGiven ? _onGiven : _onLate).run();
                }, () ->
                {
                    m_waiting.remove(_unlock.player());
                    _onGiven.run();
                }));
    }

    private boolean forget(Unlock _unlock, Throwable _error)
    {
        if (_error != null)
        {
            m_logger.log(Level.SEVERE, "This purchase is not given, the next start tries again: " + _unlock, _error);
            return false;
        }
        m_repository.delete(_unlock);
        return true;
    }
}
