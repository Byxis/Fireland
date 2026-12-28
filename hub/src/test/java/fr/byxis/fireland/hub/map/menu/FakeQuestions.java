package fr.byxis.fireland.hub.map.menu;

import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.map.MapZoneMessage;
import java.util.function.Consumer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * The windows of the zones, which MockBukkit cannot show. This class contains no test.
 */
class FakeQuestions implements ZoneQuestions
{
    private Consumer<String> m_answer;
    private HubMessage m_problem;
    private Runnable m_cancel;

    @Override
    public void askName(Player _player, String _typed, @Nullable HubMessage _problem, Consumer<String> _answer)
    {
        m_problem = _problem;
        m_answer = _answer;
    }

    @Override
    public void askReason(Player _player, String _zone, Consumer<String> _answer, Runnable _cancel)
    {
        m_answer = _answer;
        m_cancel = _cancel;
    }

    @Override
    public void confirm(Player _player, String _zone, MapZoneMessage _question, MapZoneMessage _warning, Runnable _action,
                        Runnable _cancel)
    {
        m_answer = answer -> _action.run();
        m_cancel = _cancel;
    }

    void answer(String _text)
    {
        Consumer<String> answer = m_answer;
        m_answer = null;
        answer.accept(_text);
    }

    void cancel()
    {
        m_answer = null;
        m_cancel.run();
    }

    boolean isAsking()
    {
        return m_answer != null;
    }

    HubMessage problem()
    {
        return m_problem;
    }
}
