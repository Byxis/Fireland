package fr.byxis.fireland.hub.sidebar;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;

/**
 * Record what a scoreboard sends to its player, because the server of the tests cannot name a line or hide its number.
 * This class contains no test.
 */
public class RecordingScoreboard
{
    private static final String CUSTOM_NAME = "customName";

    private final Scoreboard m_scoreboard;
    private final Map<Integer, String> m_lines = new TreeMap<>();
    private final List<String> m_changes = new ArrayList<>();
    private DisplaySlot m_slot;

    /**
     * Create the scoreboard.
     *
     * @param _delegate the one that keeps the teams
     */
    public RecordingScoreboard(Scoreboard _delegate)
    {
        Objective objective = create(Objective.class, (proxy, method, arguments) -> switch (method.getName())
        {
            case "getScore" -> score((String) arguments[0]);
            case "setDisplaySlot" -> setSlot((DisplaySlot) arguments[0]);
            case "displayName" -> record("title " + plain(arguments[0]));
            default -> null;
        });
        this.m_scoreboard = create(Scoreboard.class, (proxy, method, arguments) ->
                "registerNewObjective".equals(method.getName()) ? objective : method.invoke(_delegate, arguments));
    }

    private static <T> T create(Class<T> _type, InvocationHandler _handler)
    {
        return _type.cast(Proxy.newProxyInstance(_type.getClassLoader(), new Class<?>[] {_type}, _handler));
    }

    private Score score(String _entry)
    {
        int index = Integer.parseInt(_entry.substring(_entry.indexOf('-') + 1));
        return create(Score.class, (proxy, method, arguments) ->
        {
            if (CUSTOM_NAME.equals(method.getName()))
            {
                m_lines.put(index, plain(arguments[0]));
                record("line " + index);
            }
            return null;
        });
    }

    private Object setSlot(DisplaySlot _slot)
    {
        m_slot = _slot;
        return record(_slot == null ? "hide" : "show");
    }

    private Object record(String _change)
    {
        m_changes.add(_change);
        return null;
    }

    private static String plain(Object _text)
    {
        return PlainTextComponentSerializer.plainText().serialize((Component) _text);
    }

    /**
     * Get the scoreboard to give to the player.
     *
     * @return the scoreboard
     */
    public Scoreboard get()
    {
        return m_scoreboard;
    }

    /**
     * Get the lines.
     *
     * @return the lines from top to bottom
     */
    public List<String> lines()
    {
        return List.copyOf(m_lines.values());
    }

    /**
     * Tell if the sidebar is on the screen.
     *
     * @return true if it is shown
     */
    public boolean isShown()
    {
        return m_slot == DisplaySlot.SIDEBAR;
    }

    /**
     * Get what was sent since the last call.
     *
     * @return the changes, in order
     */
    public List<String> takeChanges()
    {
        List<String> changes = List.copyOf(m_changes);
        m_changes.clear();
        return changes;
    }
}
