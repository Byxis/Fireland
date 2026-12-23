package fr.byxis.player;

import fr.byxis.fireland.Fireland;
import fr.byxis.fireland.progression.nation.Nation;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

public class PlayerRespawn implements Listener
{

    @EventHandler
    public void playerRespawn(PlayerRespawnEvent e)
    {
        if (Fireland.getProgression().nations().nationOf(e.getPlayer()) == Nation.OUTCASTS)
        {
            Location loc = new Location(Bukkit.getWorld("world"), 341.5, 72, -209.5);
            e.setRespawnLocation(loc);
        }
    }

    /**
     * Play the sound of the death to the player.
     *
     * @param _event
     *            the death
     */
    @EventHandler
    public void onDeath(PlayerDeathEvent _event)
    {
        _event.getEntity().playSound(_event.getEntity().getLocation(), "minecraft:gun.hud.death", 10, 1);
    }
}
