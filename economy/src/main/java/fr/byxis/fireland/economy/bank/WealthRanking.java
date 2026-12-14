package fr.byxis.fireland.economy.bank;

import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.economy.task.Background;
import fr.byxis.fireland.economy.wallet.Purses;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Ranks the players by what they have on them and in the bank.
 */
public class WealthRanking
{
    private final Purses m_purses;
    private final SessionStore<BankAccount> m_accounts;
    private final BankAccountRepository m_repository;
    private final HiddenPlayerRepository m_hidden;
    private final Background m_background;

    /**
     * Create the ranking.
     *
     * @param _purses     the pocket money
     * @param _accounts   the banks of the connected players, which may not be saved yet
     * @param _repository the banks of the other players
     * @param _hidden     the players who are not ranked
     * @param _background runs what uses the database
     */
    public WealthRanking(Purses _purses, SessionStore<BankAccount> _accounts, BankAccountRepository _repository,
            HiddenPlayerRepository _hidden, Background _background)
    {
        this.m_purses = _purses;
        this.m_accounts = _accounts;
        this.m_repository = _repository;
        this.m_hidden = _hidden;
        this.m_background = _background;
    }

    /**
     * Rank every player who has money and who is not hidden.
     *
     * @param _answer    receives the players on the main thread, the richest first
     * @param _onFailure runs if the database does not answer
     */
    public void read(Consumer<List<Wealth>> _answer, Runnable _onFailure)
    {
        m_background.run(() -> new Stored(m_repository.loadMoney(), m_hidden.load()),
                stored -> _answer.accept(rank(stored.money(), stored.hidden())), _onFailure);
    }

    /**
     * Read the hidden players.
     *
     * @param _answer    receives the players on the main thread
     * @param _onFailure runs if the database does not answer
     */
    public void readHidden(Consumer<Set<UUID>> _answer, Runnable _onFailure)
    {
        m_background.run(m_hidden::load, _answer, _onFailure);
    }

    /**
     * Hide a player, or show them again.
     *
     * @param _player    the player
     * @param _isHidden  whether to hide them
     * @param _answer    receives false on the main thread if it was already so
     * @param _onFailure runs if the database does not answer
     */
    public void replaceHidden(UUID _player, boolean _isHidden, Consumer<Boolean> _answer, Runnable _onFailure)
    {
        m_background.run(() -> m_hidden.replace(_player, _isHidden), _answer, _onFailure);
    }

    private List<Wealth> rank(Map<UUID, Integer> _stored, Set<UUID> _hidden)
    {
        Map<UUID, BigDecimal> pockets = m_purses.balances();
        return Stream.of(pockets.keySet(), _stored.keySet(), m_accounts.players()).flatMap(Collection::stream)
                .distinct()
                .filter(player -> !_hidden.contains(player))
                .map(player -> new Wealth(player, pockets.getOrDefault(player, BigDecimal.ZERO),
                        BigDecimal.valueOf(m_accounts.find(player).map(BankAccount::money)
                                .orElseGet(() -> _stored.getOrDefault(player, 0)))))
                .filter(wealth -> wealth.total().signum() > 0)
                .sorted(Comparator.comparing(Wealth::total).reversed().thenComparing(Wealth::player))
                .toList();
    }

    /**
     * What the database knows.
     */
    private record Stored(Map<UUID, Integer> money, Set<UUID> hidden)
    {
    }
}
