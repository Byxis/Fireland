package fr.byxis.fireland.progression.nation;

import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.progression.player.PlayerProgress;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;
import org.bukkit.entity.Player;

/**
 * The nations and the ranks of the connected players. Nothing changes for a player who left. Call every method on the
 * main thread.
 */
public class Nations
{
    private final SessionStore<PlayerProgress> m_players;
    private final NationRules m_rules;
    private final EventPublisher m_events;

    /**
     * Create the service.
     *
     * @param _players the data of the connected players
     * @param _rules   the ranks and the prices
     * @param _events  announces the changes
     */
    public Nations(SessionStore<PlayerProgress> _players, NationRules _rules, EventPublisher _events)
    {
        this.m_players = _players;
        this.m_rules = _rules;
        this.m_events = _events;
    }

    /**
     * Get the nation, the kills and the right to choose of a player.
     *
     * @param _player the player
     * @return the allegiance
     */
    public Allegiance allegianceOf(Player _player)
    {
        return m_players.find(_player.getUniqueId()).orElse(PlayerProgress.START).allegiance();
    }

    /**
     * Get the nation of a player.
     *
     * @param _player the player
     * @return the nation
     */
    public Nation nationOf(Player _player)
    {
        return allegianceOf(_player).nation();
    }

    /**
     * Get the rank of a player in their nation.
     *
     * @param _player the player
     * @return the rank, from 0 to {@link NationRules#HIGHEST_RANK}
     */
    public int rankOf(Player _player)
    {
        return m_rules.rankOf(allegianceOf(_player));
    }

    /**
     * Get the name of the rank of a player.
     *
     * @param _player the player
     * @return the text to show
     */
    public RankName rankNameOf(Player _player)
    {
        return rankNameOf(allegianceOf(_player));
    }

    /**
     * Get the name of the rank that an allegiance gives, also for a player who left.
     *
     * @param _allegiance the nation and the kills
     * @return the text to show
     */
    public RankName rankNameOf(Allegiance _allegiance)
    {
        return new RankName(_allegiance.nation(), m_rules.rankOf(_allegiance));
    }

    /**
     * Get the kills that open the next rank.
     *
     * @param _player the player
     * @return the kills, or empty without any next rank
     */
    public Optional<Integer> killsOfNextRank(Player _player)
    {
        return m_rules.killsOfNextRank(allegianceOf(_player));
    }

    /**
     * Change a price for the nation of a merchant.
     *
     * @param _player   the player who buys
     * @param _merchant the nation of the merchant, neutral for the same price for everybody
     * @param _price    the normal price
     * @return the price for this player
     */
    public double priceFor(Player _player, Nation _merchant, double _price)
    {
        return m_rules.priceFor(allegianceOf(_player), _merchant, _price);
    }

    /**
     * Get the price to choose another nation.
     *
     * @param _player the player
     * @return the price
     */
    public ChangePrice changePrice(Player _player)
    {
        return m_rules.changePrice(allegianceOf(_player));
    }

    /**
     * Count a kill, if it matters for the nation of the player.
     *
     * @param _player the player who killed
     * @param _enemy  who was killed
     */
    public void countKill(Player _player, Enemy _enemy)
    {
        if (!isConnected(_player))
        {
            return;
        }
        int previous = rankOf(_player);
        change(_player.getUniqueId(), allegiance -> allegiance.kill(_enemy));
        int rank = rankOf(_player);
        if (rank > previous)
        {
            m_events.publish(new RankReachedEvent(_player, nationOf(_player), rank));
        }
    }

    /**
     * Choose a nation. It is saved at once, because the choice may have been paid.
     *
     * @param _player the player
     * @param _nation the nation
     * @return false if the player does not have the right to choose it
     */
    public boolean choose(Player _player, Nation _nation)
    {
        Allegiance previous = allegianceOf(_player);
        if (!isConnected(_player) || !previous.canChoose(_nation))
        {
            return false;
        }
        change(_player.getUniqueId(), allegiance -> allegiance.choose(_nation));
        m_events.publish(new NationChangedEvent(_player, previous.nation(), _nation));
        return true;
    }

    /**
     * Give the right to choose to a player who paid, or to whom the staff offers it. It is saved with the world, like a
     * payment.
     *
     * @param _player the player
     * @return false if the player left or already has the right
     */
    public boolean allowChoice(Player _player)
    {
        if (!isConnected(_player) || allegianceOf(_player).right() != ChoiceRight.NONE)
        {
            return false;
        }
        change(_player.getUniqueId(), Allegiance::buyChoice);
        return true;
    }

    private boolean isConnected(Player _player)
    {
        return m_players.find(_player.getUniqueId()).isPresent();
    }

    private void change(UUID _player, UnaryOperator<Allegiance> _change)
    {
        m_players.update(_player, progress -> progress.withAllegiance(_change.apply(progress.allegiance())));
    }
}
