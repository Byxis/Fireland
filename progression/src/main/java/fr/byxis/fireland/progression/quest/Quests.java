package fr.byxis.fireland.progression.quest;

import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.token.Tokens;
import fr.byxis.fireland.economy.wallet.Wallet;
import fr.byxis.fireland.progression.level.ExperienceAction;
import fr.byxis.fireland.progression.level.Levels;
import fr.byxis.fireland.progression.player.PlayerProgress;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import java.util.random.RandomGenerator;
import org.bukkit.entity.Player;

/**
 * The quests of the day of the connected players. Nothing changes for a player who left. Call every method on the main
 * thread.
 */
public class Quests
{
    private static final String BONUS_DETAIL = "bonus";

    private final SessionStore<PlayerProgress> m_players;
    private final QuestFile m_file;
    private final Wallet m_wallet;
    private final Tokens m_tokens;
    private final Levels m_levels;
    private final EventPublisher m_events;
    private final Clock m_clock;
    private final RandomGenerator m_random;

    /**
     * Create the service.
     *
     * @param _players the data of the connected players
     * @param _file    the quests and their bonus
     * @param _wallet  the pocket money
     * @param _tokens  the tokens
     * @param _levels  receives the experience of the finished quests
     * @param _events  announces the finished quests and the new ones
     * @param _clock   the current time, whose zone decides when the day changes
     * @param _random  the source of the draw
     */
    public Quests(SessionStore<PlayerProgress> _players, QuestFile _file, Wallet _wallet, Tokens _tokens,
            Levels _levels, EventPublisher _events, Clock _clock, RandomGenerator _random)
    {
        this.m_players = _players;
        this.m_file = _file;
        this.m_wallet = _wallet;
        this.m_tokens = _tokens;
        this.m_levels = _levels;
        this.m_events = _events;
        this.m_clock = _clock;
        this.m_random = _random;
    }

    /**
     * Get the quests of a connected player.
     *
     * @param _player the player
     * @return the quests of today
     * @throws IllegalStateException if the player is not connected
     */
    public DailyQuests of(Player _player)
    {
        refresh(_player);
        return m_players.find(_player.getUniqueId()).map(PlayerProgress::quests)
                .orElseThrow(() -> new IllegalStateException("No quests for " + _player.getName()));
    }

    /**
     * Give new quests if the day changed, with the bonus that was not taken, and replace the quests that were removed.
     *
     * @param _player the player
     */
    public void refresh(Player _player)
    {
        m_players.find(_player.getUniqueId()).ifPresent(progress ->
        {
            LocalDate today = LocalDate.now(m_clock);
            DailyQuests current = progress.quests();
            if (current == null)
            {
                renew(_player, m_file.book().firstDay(today, m_random), false);
            }
            else if (current.date().isBefore(today))
            {
                renew(_player, m_file.book().nextDay(current, today, m_random), current.isBonusReady());
            }
            else
            {
                DailyQuests repaired = m_file.book().repair(current, m_random);
                if (!repaired.equals(current))
                {
                    store(_player.getUniqueId(), repaired);
                }
            }
        });
    }

    /**
     * Give other quests for the same day. A bonus that was taken is not given again.
     *
     * @param _player the player
     */
    public void reset(Player _player)
    {
        DailyQuests previous = of(_player);
        DailyQuests chosen = m_file.book().firstDay(previous.date(), m_random);
        renew(_player, new DailyQuests(chosen.date(), chosen.quests(), previous.isBonusTaken()), false);
    }

    /**
     * Count what a player did, and pay the quests that it finishes.
     *
     * @param _player the player
     * @param _action what the player did
     */
    public void record(Player _player, QuestAction _action)
    {
        if (m_players.find(_player.getUniqueId()).isEmpty())
        {
            return;
        }
        for (QuestProgress progress : of(_player).quests())
        {
            Quest quest = m_file.book().get(progress.quest());
            QuestProgress advanced = progress.advance(quest.objective(), _action);
            if (!advanced.equals(progress))
            {
                m_players.update(_player.getUniqueId(),
                        current -> current.withQuests(current.quests().with(advanced)));
                if (advanced.isFinished())
                {
                    complete(_player, quest);
                }
            }
        }
    }

    /**
     * Give the bonus of the day, if every quest is finished.
     *
     * @param _player the player
     * @return false if a quest is not finished or if the bonus was taken
     */
    public boolean takeBonus(Player _player)
    {
        DailyQuests quests = of(_player);
        if (!quests.isBonusReady())
        {
            return false;
        }
        store(_player.getUniqueId(), quests.takeBonus());
        giveBonus(_player);
        return true;
    }

    private void renew(Player _player, DailyQuests _quests, boolean _isBonusGiven)
    {
        store(_player.getUniqueId(), _quests);
        if (_isBonusGiven)
        {
            giveBonus(_player);
        }
        m_events.publish(new QuestsRenewedEvent(_player, _isBonusGiven));
    }

    private void store(UUID _player, DailyQuests _quests)
    {
        m_players.update(_player, progress -> progress.withQuests(_quests));
    }

    private void complete(Player _player, Quest _quest)
    {
        pay(_player, _quest.money(), _quest.tokens(), _quest.id());
        m_levels.addExperience(_player, ExperienceAction.QUEST);
        m_events.publish(new QuestCompletedEvent(_player, _quest));
    }

    private void giveBonus(Player _player)
    {
        pay(_player, m_file.bonus().money(), m_file.bonus().tokens(), BONUS_DETAIL);
    }

    private void pay(Player _player, int _money, int _tokens, String _detail)
    {
        m_wallet.give(_player, BigDecimal.valueOf(_money), Reason.QUEST);
        m_tokens.give(_player.getUniqueId(), _tokens, Reason.QUEST, _detail);
    }
}
