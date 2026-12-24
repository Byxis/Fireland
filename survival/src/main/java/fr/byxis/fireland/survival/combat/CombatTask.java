package fr.byxis.fireland.survival.combat;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.survival.SurvivalMessage;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;

/**
 * Show the time left to the players in combat, and tell them when it is over. Run it on the main thread.
 */
public class CombatTask
{
    /** How often the task runs. */
    public static final long PERIOD_TICKS = 20;

    private final Combats m_combats;
    private final CombatBars m_bars;
    private final Messages m_messages;

    /**
     * Create the task.
     *
     * @param _combats  who is in combat
     * @param _bars     shows the time left
     * @param _messages the texts
     */
    public CombatTask(Combats _combats, CombatBars _bars, Messages _messages)
    {
        this.m_combats = _combats;
        this.m_bars = _bars;
        this.m_messages = _messages;
    }

    /**
     * Update the connected players.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        Set<UUID> ended = m_combats.removeEnded();
        for (Player player : _players)
        {
            if (ended.contains(player.getUniqueId()))
            {
                m_bars.hide(player);
                m_messages.info(player, SurvivalMessage.COMBAT_ENDED);
            }
            else if (m_combats.isFighting(player.getUniqueId()))
            {
                m_bars.show(player, m_combats.remaining(player.getUniqueId()));
            }
        }
    }
}
