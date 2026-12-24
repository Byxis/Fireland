package fr.byxis.player.items.compass;

import fr.byxis.fireland.Fireland;
import fr.byxis.fireland.utilities.InGameUtilities;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.jetbrains.annotations.NotNull;

public class Compass implements @NotNull Listener
{

    private final Fireland main;

    public Compass(Fireland _main)
    {
        this.main = _main;
    }

    @EventHandler
    public void playerInteraction(PlayerInteractEvent e)
    {
        if ((e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK) && e.getItem() != null)
        {
            if (e.getItem().getType() == Material.COMPASS && e.getPlayer().getCooldown(Material.COMPASS) <= 0)
            {
                e.getPlayer().setCooldown(Material.COMPASS, 200);
                InGameUtilities.sendPlayerInformation(e.getPlayer(), "X:" + e.getPlayer().getLocation().getBlockX() + "   Y:"
                        + e.getPlayer().getLocation().getBlockY() + "   Z:" + e.getPlayer().getLocation().getBlockZ());
                String position = e.getPlayer().getName() + " se trouve aux coordonnées :   X:" + e.getPlayer().getLocation().getBlockX()
                        + "   Y:" + e.getPlayer().getLocation().getBlockY() + "   Z:" + e.getPlayer().getLocation().getBlockZ();
                for (UUID member : Fireland.getFactions().factions().membersOf(e.getPlayer().getUniqueId()))
                {
                    Player ally = Bukkit.getPlayer(member);
                    if (ally != null && !ally.equals(e.getPlayer()))
                    {
                        InGameUtilities.sendPlayerInformation(ally, position);
                    }
                }
            }
        }
    }
}
