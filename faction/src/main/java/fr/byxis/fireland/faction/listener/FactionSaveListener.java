package fr.byxis.fireland.faction.listener;

import fr.byxis.fireland.core.session.PlayerDataSaveEvent;
import fr.byxis.fireland.faction.Factions;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Save the factions at the same moment as the pockets and the inventories of the players.
 */
public class FactionSaveListener implements Listener
{
    private final Factions m_factions;

    /**
     * Create the listener.
     *
     * @param _factions the factions
     */
    public FactionSaveListener(Factions _factions)
    {
        this.m_factions = _factions;
    }

    /**
     * Save every faction.
     *
     * @param _event the save of the players
     */
    @EventHandler
    public void onSave(PlayerDataSaveEvent _event)
    {
        m_factions.saveAll();
    }
}
