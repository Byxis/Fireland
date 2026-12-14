package fr.byxis.fireland.economy.bank;

import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.economy.task.Background;
import fr.byxis.fireland.economy.wallet.Purses;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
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
    private final Background m_background;

    /**
     * Create the ranking.
     *
     * @param _purses     the pocket money
     * @param _accounts   the banks of the connected players, which may not be saved yet
     * @param _repository the banks of the other players
     * @param _background runs what uses the database
     */
    public WealthRanking(Purses _purses, SessionStore<BankAccount> _accounts, BankAccountRepository _repository,
            Background _background)
    {
        this.m_purses = _purses;
        this.m_accounts = _accounts;
        this.m_repository = _repository;
        this.m_background = _background;
    }

    /**
     * Rank every player who has money.
     *
     * @param _answer    receives the players on the main thread, the richest first
     * @param _onFailure runs if the database does not answer
     */
    public void read(Consumer<List<Wealth>> _answer, Runnable _onFailure)
    {
        m_background.run(m_repository::loadMoney, stored -> _answer.accept(rank(stored)), _onFailure);
    }

    private List<Wealth> rank(Map<UUID, Integer> _stored)
    {
        Map<UUID, BigDecimal> pockets = m_purses.balances();
        return Stream.of(pockets.keySet(), _stored.keySet(), m_accounts.players()).flatMap(Collection::stream)
                .distinct()
                .map(player -> new Wealth(player, pockets.getOrDefault(player, BigDecimal.ZERO),
                        BigDecimal.valueOf(m_accounts.find(player).map(BankAccount::money)
                                .orElseGet(() -> _stored.getOrDefault(player, 0)))))
                .filter(wealth -> wealth.total().signum() > 0)
                .sorted(Comparator.comparing(Wealth::total).reversed().thenComparing(Wealth::player))
                .toList();
    }
}
