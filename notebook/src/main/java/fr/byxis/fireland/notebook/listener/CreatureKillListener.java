package fr.byxis.fireland.notebook.listener;

import fr.byxis.fireland.notebook.Notebooks;
import fr.byxis.fireland.notebook.player.Fact;
import io.lumine.mythic.bukkit.events.MythicMobDeathEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Keep the creatures of MythicMobs that the players kill. It is created only when that plugin is there.
 */
public class CreatureKillListener implements Listener
{
    private final Notebooks m_notebooks;

    /**
     * Create the listener.
     *
     * @param _notebooks the notebooks
     */
    public CreatureKillListener(Notebooks _notebooks)
    {
        this.m_notebooks = _notebooks;
    }

    /**
     * Keep the creature for the player who killed it.
     *
     * @param _event the death
     */
    @EventHandler
    public void onDeath(MythicMobDeathEvent _event)
    {
        if (_event.getKiller() instanceof Player player)
        {
            m_notebooks.record(player, new Fact(Fact.Kind.CREATURE, _event.getMobType().getInternalName()));
        }
    }
}
