package fr.byxis.faction.zone;

import fr.byxis.faction.FactionLink;
import fr.byxis.faction.zone.zoneclass.ZoneClass;
import fr.byxis.fireland.Fireland;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;

public class ZoneEvent implements Listener
{

    private final DataZone data;
    public ZoneEvent(DataZone _data)
    {
        this.data = _data;
    }

    @EventHandler
    public void clickEvent(PlayerInteractEvent e)
    {
        if (e.getClickedBlock() != null
                && (e.getClickedBlock().getType() == Material.TARGET || e.getClickedBlock().getType() == Material.OAK_FENCE
                        || e.getClickedBlock().getType() == Material.STONE_BRICK_WALL)
                && e.getAction().isRightClick() && e.getPlayer().getItemInHand().getType() == Material.AIR)
        {
            for (ZoneClass zone : data.getZones())
            {
                if (zone.getLocation().getX() == e.getClickedBlock().getLocation().getX()
                        && zone.getLocation().getZ() == e.getClickedBlock().getLocation().getZ()
                        && (zone.getLocation().getY() == e.getClickedBlock().getLocation().getY()
                                || zone.getLocation().getY() == e.getClickedBlock().getLocation().getY() - 1
                                || zone.getLocation().getY() == e.getClickedBlock().getLocation().getY() - 2
                                || zone.getLocation().getY() == e.getClickedBlock().getLocation().getY() - 3
                                || zone.getLocation().getY() == e.getClickedBlock().getLocation().getY() - 4))
                {
                    if (zone.isClaimed())
                    {
                        if (FactionLink.factionOf(e.getPlayer())
                                .filter(faction -> faction.name().equalsIgnoreCase(zone.getClaimer())).isPresent())
                        {
                            Fireland.getFactions().menu().open(e.getPlayer());
                        }
                    }
                    break;
                }
            }
        }
    }
}
