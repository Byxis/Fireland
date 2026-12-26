package fr.byxis.fireland.faction.zone;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.FactionTexts;
import java.util.HashMap;
import java.util.Map;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Bukkit;

/**
 * Tells how a capture goes: everyone when it begins, and the players around the zone while the points go up or down.
 */
class CaptureNews implements ZoneView
{
    private static final int ANNOUNCED_PERCENT = 5;
    private static final int STEP_PERCENT = 10;
    private static final Sound STEP = sound("entity.experience_orb.pickup");
    private static final Sound PROGRESS = sound("block.note_block.basedrum");
    private static final Sound LOSS = sound("block.note_block.bass");

    private final Messages m_messages;
    private final Map<String, Boolean> m_rising = new HashMap<>();

    /**
     * Create the news.
     *
     * @param _messages the texts
     */
    CaptureNews(Messages _messages)
    {
        this.m_messages = _messages;
    }

    @Override
    public void show(ZoneState _state)
    {
        if (!_state.isActive() || _state.percent() == _state.before())
        {
            return;
        }
        boolean isRising = _state.percent() > _state.before();
        boolean wasRising = Boolean.TRUE.equals(m_rising.put(_state.zone().id(), isRising));
        if (isRising)
        {
            tellProgress(_state);
        }
        else
        {
            tellLoss(_state, wasRising);
        }
    }

    @Override
    public void remove(Zone _zone)
    {
        m_rising.remove(_zone.id());
    }

    private void tellProgress(ZoneState _state)
    {
        boolean isStep = _state.percent() / STEP_PERCENT > _state.before() / STEP_PERCENT;
        _state.presence().near().forEach(player -> player.playSound(isStep ? STEP : PROGRESS));
        if (_state.before() < ANNOUNCED_PERCENT && _state.percent() >= ANNOUNCED_PERCENT)
        {
            _state.holder().ifPresent(faction -> Bukkit.getOnlinePlayers().forEach(player ->
                    m_messages.error(player, ZoneMessage.ATTACKED, ZoneMessage.zone(_state.zone()),
                            FactionTexts.faction(faction))));
        }
    }

    private void tellLoss(ZoneState _state, boolean _wasRising)
    {
        _state.presence().near().forEach(player ->
        {
            player.playSound(LOSS);
            if (_wasRising)
            {
                m_messages.error(player, ZoneMessage.LOSING);
            }
        });
    }

    private static Sound sound(String _name)
    {
        return Sound.sound(Key.key(_name), Sound.Source.AMBIENT, 1, 1);
    }
}
