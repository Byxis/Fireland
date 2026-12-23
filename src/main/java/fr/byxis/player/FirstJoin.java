package fr.byxis.player;

import fr.byxis.fireland.Fireland;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Send the new players to the tutorial, and give them a compass.
 */
public class FirstJoin implements Listener
{

    private final Fireland main;

    /**
     * Create the listener.
     *
     * @param _main the plugin
     */
    public FirstJoin(Fireland _main)
    {
        this.main = _main;
    }

    /**
     * Welcome a new player.
     *
     * @param e the player who joins
     */
    @EventHandler
    public void firstPlayerJoin(PlayerJoinEvent e)
    {
        if (!main.getCfgm().getPlayerDB().contains("hasplayedbefore." + e.getPlayer().getUniqueId()))
        {
            main.getCfgm().getPlayerDB().set("hasplayedbefore." + e.getPlayer().getUniqueId(), true);
            main.getCfgm().savePlayerDB();
            e.getPlayer().teleport(new Location(Bukkit.getWorld("tutorial"), 0.5, -51, -0.5));
            new BukkitRunnable()
            {
                @Override
                public void run()
                {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "wm give " + e.getPlayer().getName() + " Boussole");
                }
            }.runTaskLater(main, 20);
        }
    }
}
