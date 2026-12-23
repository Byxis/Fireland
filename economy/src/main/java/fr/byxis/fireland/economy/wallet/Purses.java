package fr.byxis.fireland.economy.wallet;

import fr.byxis.fireland.economy.task.Background;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The pocket money of every player, connected or not, because the other plugins can pay a player who is away. It stays in
 * memory and is saved with the world. The balances can be read and changed from any thread.
 */
public class Purses
{
    /** The highest balance, the same as in EssentialsX. */
    public static final BigDecimal MAXIMUM = new BigDecimal("10000000000000");

    private static final int DECIMALS = 2;

    private final PurseRepository m_repository;
    private final Background m_background;
    private final Logger m_logger;
    private final Map<UUID, BigDecimal> m_balances = new ConcurrentHashMap<>();
    private final Map<UUID, BigDecimal> m_unsaved = new ConcurrentHashMap<>();

    /**
     * Create the purses, which are empty until they are loaded.
     *
     * @param _repository reads and writes the balances
     * @param _background runs what uses the database
     * @param _logger     where the failures are written
     */
    public Purses(PurseRepository _repository, Background _background, Logger _logger)
    {
        this.m_repository = _repository;
        this.m_background = _background;
        this.m_logger = _logger;
    }

    /**
     * Read every balance. It blocks, so call it when the server starts.
     */
    public void load()
    {
        m_balances.putAll(m_repository.load());
    }

    /**
     * Round an amount to the cent.
     *
     * @param _amount the amount
     * @return the amount that can be stored
     */
    public static BigDecimal round(BigDecimal _amount)
    {
        return _amount.setScale(DECIMALS, RoundingMode.HALF_UP);
    }

    /**
     * Get the money of a player.
     *
     * @param _uuid the player
     * @return the balance, 0 for an unknown player
     */
    public BigDecimal balance(UUID _uuid)
    {
        return m_balances.getOrDefault(_uuid, round(BigDecimal.ZERO));
    }

    /**
     * Get the money of every player who has ever had some.
     *
     * @return a copy of the balances
     */
    public Map<UUID, BigDecimal> balances()
    {
        return Map.copyOf(m_balances);
    }

    /**
     * Add or remove money.
     *
     * @param _uuid   the player
     * @param _amount what to add, negative to remove it
     * @return false if the balance would be negative or too high, then nothing changes
     */
    public boolean add(UUID _uuid, BigDecimal _amount)
    {
        BigDecimal amount = round(_amount);
        boolean[] isDone = new boolean[1];
        m_balances.compute(_uuid, (uuid, current) ->
        {
            BigDecimal balance = Optional.ofNullable(current).orElse(round(BigDecimal.ZERO)).add(amount);
            isDone[0] = isAllowed(balance);
            if (!isDone[0])
            {
                return current;
            }
            m_unsaved.put(uuid, balance);
            return balance;
        });
        return isDone[0];
    }

    private static boolean isAllowed(BigDecimal _balance)
    {
        return _balance.signum() >= 0 && _balance.compareTo(MAXIMUM) <= 0;
    }

    /**
     * Save every balance that changed. The work is done off the main thread.
     */
    public void saveAll()
    {
        write(Map.copyOf(m_unsaved));
    }

    /**
     * Save the balance of one player. The work is done off the main thread.
     *
     * @param _uuid the player
     */
    public void save(UUID _uuid)
    {
        Optional.ofNullable(m_unsaved.get(_uuid)).ifPresent(balance -> write(Map.of(_uuid, balance)));
    }

    /**
     * Count the balances that are not in the database yet.
     *
     * @return the number of players
     */
    public int countUnsaved()
    {
        return m_unsaved.size();
    }

    private void write(Map<UUID, BigDecimal> _balances)
    {
        if (!_balances.isEmpty())
        {
            m_background.run(() -> m_repository.save(_balances), () -> _balances.forEach(m_unsaved::remove),
                    () -> m_logger.log(Level.SEVERE, "The pocket money of {0} players is not saved yet",
                            _balances.size()));
        }
    }
}
