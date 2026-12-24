package fr.byxis.fireland.survival.hallucination;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * Remember what each player would see and hear. This class contains no test.
 */
final class FakeIllusions implements Illusions
{
    private final List<Location> m_steps = new ArrayList<>();
    private final Map<Integer, Location> m_visible = new HashMap<>();
    private final List<Float> m_turns = new ArrayList<>();
    private boolean m_isWalled;
    private int m_lastId;

    void buildWalls()
    {
        m_isWalled = true;
    }

    List<Location> steps()
    {
        return m_steps;
    }

    List<Location> visible()
    {
        return List.copyOf(m_visible.values());
    }

    List<Float> turns()
    {
        return m_turns;
    }

    @Override
    public boolean isInSight(Player _player, Location _place)
    {
        return !m_isWalled;
    }

    @Override
    public void playStep(Player _player, Location _place)
    {
        m_steps.add(_place);
    }

    @Override
    public int show(Player _player, Location _place)
    {
        m_lastId++;
        m_visible.put(m_lastId, _place);
        return m_lastId;
    }

    @Override
    public void turn(Player _player, int _id, float _yaw)
    {
        m_turns.add(_yaw);
    }

    @Override
    public void hide(Player _player, int _id)
    {
        m_visible.remove(_id);
    }
}
