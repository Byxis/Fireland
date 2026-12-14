package fr.byxis.fireland.economy.booster;

import com.codisimus.plugins.phatloots.events.PreLootEvent;
import com.codisimus.plugins.phatloots.events.PreMobDropLootEvent;
import com.codisimus.plugins.phatloots.events.PrePlayerLootEvent;
import java.util.List;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Give more loots while a booster is active. PhatLoots adds the bonus to the chance of each item, in points: an item
 * with 4 % of chance has 6 % with a bonus of 2. Register this listener only if PhatLoots is there.
 */
public class LootBonusListener implements Listener
{
    private final Boosters m_boosters;
    private final List<Double> m_points;

    /**
     * Create the listener.
     *
     * @param _boosters gives the active booster
     * @param _points   the bonus of each level, the weakest first
     */
    public LootBonusListener(Boosters _boosters, List<Double> _points)
    {
        if (_points.size() != BoosterLevel.MAXIMUM || _points.stream().anyMatch(points -> points < 0))
        {
            throw new IllegalArgumentException("Each level of booster needs a bonus of zero or more, not " + _points);
        }
        this.m_boosters = _boosters;
        this.m_points = List.copyOf(_points);
    }

    /**
     * Improve the content of a chest.
     *
     * @param _event the chest that a player opens
     */
    @EventHandler
    public void onChest(PrePlayerLootEvent _event)
    {
        improve(_event);
    }

    /**
     * Improve what a creature drops.
     *
     * @param _event the creature that a player killed
     */
    @EventHandler
    public void onCreature(PreMobDropLootEvent _event)
    {
        improve(_event);
    }

    private void improve(PreLootEvent _event)
    {
        m_boosters.active().ifPresent(booster -> _event.setLootingBonus(
                _event.getLootingBonus() + m_points.get(booster.level().number() - 1)));
    }
}
