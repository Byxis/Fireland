package fr.byxis.fireland.progression.level;

import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.progression.player.PlayerProgress;
import java.util.function.IntSupplier;
import java.util.function.UnaryOperator;
import org.bukkit.entity.Player;

/**
 * The levels of the connected players. Nothing changes for a player who left. Call every method on the main thread.
 */
public class Levels
{
    private final SessionStore<PlayerProgress> m_players;
    private final ExperienceFile m_experience;
    private final LevelFile m_levels;
    private final IntSupplier m_boosterPercent;
    private final EventPublisher m_events;

    /**
     * Create the service.
     *
     * @param _players        the data of the connected players
     * @param _experience     the points and the curve
     * @param _levels         the level of each shop
     * @param _boosterPercent gives what the active booster adds, in percent
     * @param _events         announces the new levels
     */
    public Levels(SessionStore<PlayerProgress> _players, ExperienceFile _experience, LevelFile _levels,
            IntSupplier _boosterPercent, EventPublisher _events)
    {
        this.m_players = _players;
        this.m_experience = _experience;
        this.m_levels = _levels;
        this.m_boosterPercent = _boosterPercent;
        this.m_events = _events;
    }

    /**
     * Get the level and the experience of a player.
     *
     * @param _player the player
     * @return the progress
     */
    public LevelProgress progressOf(Player _player)
    {
        return find(_player).level();
    }

    /**
     * Get the level of a player.
     *
     * @param _player the player
     * @return the level
     */
    public int levelOf(Player _player)
    {
        return progressOf(_player).level();
    }

    /**
     * Get the curve of the levels.
     *
     * @return the curve
     */
    public ExperienceCurve curve()
    {
        return m_experience.curve();
    }

    /**
     * Give the experience of something that a nation may favor.
     *
     * @param _player the player
     * @param _gain   the points and the favored nation
     */
    public void addExperience(Player _player, ExperienceGain _gain)
    {
        grant(_player, _gain.pointsFor(find(_player).allegiance().nation(), m_experience.share(),
                m_boosterPercent.getAsInt()));
    }

    /**
     * Give the experience of an action.
     *
     * @param _player the player
     * @param _action the action
     */
    public void addExperience(Player _player, ExperienceAction _action)
    {
        addExperience(_player, m_experience.action(_action));
    }

    /**
     * Give experience that is the same for every nation.
     *
     * @param _player the player
     * @param _points the points, before the booster
     */
    public void addExperience(Player _player, int _points)
    {
        addExperience(_player, new ExperienceGain(_points, null));
    }

    /**
     * Give an exact amount of experience, without any booster.
     *
     * @param _player the player
     * @param _points the points
     */
    public void grant(Player _player, int _points)
    {
        change(_player, level -> level.add(_points, curve()));
    }

    /**
     * Change the level of a player, who loses the experience of the current one.
     *
     * @param _player the player
     * @param _level  the new level
     */
    public void set(Player _player, int _level)
    {
        change(_player, level -> LevelProgress.at(_level, curve()));
    }

    /**
     * Get the level that opens a shop.
     *
     * @param _shop the name of the shop
     * @return the level, 0 if it is open to everybody
     */
    public int levelOfShop(String _shop)
    {
        return m_levels.levelOfShop(_shop);
    }

    /**
     * Tell if a player can use a shop.
     *
     * @param _player the player
     * @param _shop   the name of the shop
     * @return whether the level is high enough
     */
    public boolean opens(Player _player, String _shop)
    {
        return levelOf(_player) >= levelOfShop(_shop);
    }

    private PlayerProgress find(Player _player)
    {
        return m_players.find(_player.getUniqueId()).orElse(PlayerProgress.START);
    }

    private void change(Player _player, UnaryOperator<LevelProgress> _change)
    {
        if (m_players.find(_player.getUniqueId()).isEmpty())
        {
            return;
        }
        int previous = levelOf(_player);
        int current = m_players.update(_player.getUniqueId(),
                progress -> progress.withLevel(_change.apply(progress.level()))).level().level();
        if (current > previous)
        {
            m_events.publish(new LevelReachedEvent(_player, previous, current));
        }
    }
}
