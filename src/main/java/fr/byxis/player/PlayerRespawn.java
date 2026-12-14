package fr.byxis.player;

import static fr.byxis.player.level.LevelStorage.getPlayerLevel;

import fr.byxis.player.level.LevelStorage;
import fr.byxis.player.level.PlayerLevel;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerRespawnEvent;

public class PlayerRespawn implements Listener
{

    @EventHandler
    public void playerRespawn(PlayerRespawnEvent e)
    {
        PlayerLevel pl = getPlayerLevel(e.getPlayer().getUniqueId());
        if (pl.getNation().equals(LevelStorage.Nation.Bannis))
        {
            Location loc = new Location(Bukkit.getWorld("world"), 341.5, 72, -209.5);
            e.setRespawnLocation(loc);
        }
    }
}
