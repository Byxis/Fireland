package fr.byxis.fireland.survival.combat;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.survival.SurvivalMessage;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;

/**
 * Tell an attacker why a fight is refused. The same reason stays silent for a while, because a firearm hits many times
 * per second.
 */
public class RefusalNotices
{
    static final Duration SILENCE = Duration.ofSeconds(3);

    private final Messages m_messages;
    private final InstantSource m_clock;
    private final Map<UUID, Notice> m_last = new HashMap<>();

    /**
     * Create the notices.
     *
     * @param _messages the texts
     * @param _clock    the current time
     */
    public RefusalNotices(Messages _messages, InstantSource _clock)
    {
        this.m_messages = _messages;
        this.m_clock = _clock;
    }

    /**
     * Tell the reason, if there is something to learn from it.
     *
     * @param _attacker who hurts
     * @param _refusal  the reason
     */
    public void tell(Player _attacker, FightRefusal _refusal)
    {
        switch (_refusal)
        {
            case VICTIM_LEVEL -> tell(_attacker, _refusal, SurvivalMessage.COMBAT_VICTIM_LEVEL);
            case ATTACKER_LEVEL -> tell(_attacker, _refusal, SurvivalMessage.COMBAT_ATTACKER_LEVEL);
            case PROTECTED, ALLIES ->
            {
            }
        }
    }

    private void tell(Player _attacker, FightRefusal _refusal, SurvivalMessage _message)
    {
        Instant now = m_clock.instant();
        Notice last = m_last.get(_attacker.getUniqueId());
        if (last == null || last.refusal() != _refusal || !now.isBefore(last.silentUntil()))
        {
            m_last.put(_attacker.getUniqueId(), new Notice(_refusal, now.plus(SILENCE)));
            m_messages.error(_attacker, _message);
        }
    }

    /**
     * Forget a player who leaves.
     *
     * @param _player the player
     */
    public void forget(Player _player)
    {
        m_last.remove(_player.getUniqueId());
    }

    private record Notice(FightRefusal refusal, Instant silentUntil)
    {
    }
}
