package fr.byxis.fireland.nest.listener;

import com.codisimus.plugins.phatloots.events.PrePlayerLootEvent;
import fr.byxis.fireland.nest.expedition.Expedition;
import fr.byxis.fireland.nest.expedition.ExpeditionService;
import fr.byxis.fireland.nest.file.NestSettings;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Improves the chests of the hard difficulties. The points are added to those of a booster. Register this listener only if
 * PhatLoots is there.
 */
public class ChestListener implements Listener
{
    private final ExpeditionService m_expeditions;
    private final NestSettings m_settings;

    /**
     * Create the listener.
     *
     * @param _expeditions the groups
     * @param _settings    the points of each difficulty
     */
    public ChestListener(ExpeditionService _expeditions, NestSettings _settings)
    {
        this.m_expeditions = _expeditions;
        this.m_settings = _settings;
    }

    /**
     * Add the points of the difficulty.
     *
     * @param _event the chest that a player opens
     */
    @EventHandler
    public void onChest(PrePlayerLootEvent _event)
    {
        m_expeditions.of(_event.getLooter().getUniqueId()).flatMap(Expedition::difficulty)
                .ifPresent(difficulty -> _event.setLootingBonus(
                        _event.getLootingBonus() + m_settings.bonuses().get(difficulty).lootPoints()));
    }
}
