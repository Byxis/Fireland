package fr.byxis.event;

import fr.byxis.fireland.Fireland;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class Join implements Listener
{

    private final Fireland main;

    public Join(Fireland _main)
    {
        this.main = _main;
    }

    @EventHandler
    public void playerJoin(PlayerJoinEvent e)
    {
        main.getConfig().set("door." + e.getPlayer().getUniqueId(), false);
    }
}
