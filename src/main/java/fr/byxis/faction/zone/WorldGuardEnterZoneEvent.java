package fr.byxis.faction.zone;

import de.netzkronehd.wgregionevents.events.RegionEnterEvent;
import de.netzkronehd.wgregionevents.events.RegionLeftEvent;
import fr.byxis.faction.FactionLink;
import fr.byxis.faction.zone.zoneclass.ZoneClass;
import fr.byxis.fireland.Fireland;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.Perk;
import fr.byxis.fireland.utilities.InGameUtilities;
import java.util.Date;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class WorldGuardEnterZoneEvent implements Listener
{

    private final DataZone data;

    public WorldGuardEnterZoneEvent(DataZone _data)
    {
        this.data = _data;
    }

    @EventHandler
    public void zoneEnter(RegionEnterEvent e)
    {
        ZoneClass captureZone = null;
        ZoneClass capturedZone = null;
        Player p = e.getPlayer();
        for (ZoneClass zone : data.getZones())
        {
            if (e.getRegion().getId().contains("zonecapture-" + zone.getName()))
            {
                captureZone = zone;
                break;
            }
            else if (e.getRegion().getId().contains("zoneenter-" + zone.getName()))
            {
                capturedZone = zone;
                data.addPlayerToZoneEnter(zone.getName(), p);
                break;
            }
        }
        if (captureZone == null)
        {
            if (capturedZone != null && capturedZone.isClaimed())
            {
                p.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                        new TextComponent("§7Vous entrez dans la zone " + capturedZone.getFormattedName() + " contrôlée par "
                                + FactionLink.colorOf(capturedZone.getClaimer()) + capturedZone.getClaimer()));
                InGameUtilities.playPlayerSound(p, "gun.hud.enter_area", SoundCategory.AMBIENT, 1, 1);
            }
            else if (capturedZone != null)
            {
                capturedZone.addBar(p);
                p.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                        new TextComponent("§7Vous entrez dans la zone " + capturedZone.getFormattedName()));
                InGameUtilities.playPlayerSound(p, "gun.hud.enter_area", SoundCategory.AMBIENT, 1, 1);
            }
            return;
        }

        Faction info = FactionLink.factionOf(p).orElse(null);
        if (info == null || !info.owns(Perk.ZONE_CAPTURE))
        {
            return;
        }
        if (captureZone.isClaimed() && !captureZone.isClaimable())
        {
            return;
        }

        if (Fireland.getProgression().levels().levelOf(p) < 10)
        {
            InGameUtilities.sendPlayerError(p, "Vous devez atteindre le niveau 10 pour capturer une zone.");
            return;
        }

        if (isTimeToCapture() && captureZone.isClaimable())

            if (!data.isCapturing(captureZone.getName(), info.name()) && captureZone.isClaimable() && isTimeToCapture())
            {
                data.addCapturing(captureZone.getName(), info.name(), p);
            }
    }

    @EventHandler
    public void zoneLeft(RegionLeftEvent e)
    {
        ZoneClass captureZone = null;
        ZoneClass capturedZone = null;
        Player p = e.getPlayer();
        for (ZoneClass zone : data.getZones())
        {
            if (e.getRegion().getId().contains("zonecapture-" + zone.getName()))
            {
                captureZone = zone;
                break;
            }
            else if (e.getRegion().getId().contains("zoneenter-" + zone.getName()))
            {
                capturedZone = zone;
                data.remPlayerToZoneEnter(zone.getName(), p);
                break;
            }
        }
        if (captureZone == null)
        {
            if (capturedZone != null && capturedZone.isClaimed())
            {
                p.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                        new TextComponent("§cVous quittez dans la zone " + capturedZone.getFormattedName() + " contrôlée par "
                                + FactionLink.colorOf(capturedZone.getClaimer()) + capturedZone.getClaimer()));
                InGameUtilities.playPlayerSound(p, "gun.hud.leaving_area", SoundCategory.AMBIENT, 1, 1);
            }
            else if (capturedZone != null)
            {
                capturedZone.removeBar(p);
                p.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                        new TextComponent("§7Vous quittez dans la zone " + capturedZone.getFormattedName()));
                InGameUtilities.playPlayerSound(p, "gun.hud.leaving_area", SoundCategory.AMBIENT, 1, 1);
            }
            return;
        }
        Faction info = FactionLink.factionOf(p).orElse(null);

        if (info == null || !info.owns(Perk.ZONE_CAPTURE))
        {
            return;
        }
        data.removeCapturing(captureZone.getName(), info.name(), p);
    }

    @EventHandler
    public void onDisconnect(PlayerQuitEvent e)
    {
        Player p = e.getPlayer();
        Faction info = FactionLink.factionOf(p).orElse(null);
        if (info == null)
        {
            return;
        }
        for (ZoneClass zone : data.getZones())
        {
            data.removeCapturing(zone.getName(), info.name(), p);
        }
        data.remPlayerToZoneEnter(p);
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent e)
    {
        Player p = e.getPlayer();
        Faction info = FactionLink.factionOf(p).orElse(null);
        if (info == null)
        {
            return;
        }
        for (ZoneClass zone : data.getZones())
        {
            data.removeCapturing(zone.getName(), info.name(), p);
        }
        data.remPlayerToZoneEnter(p);
    }

    public static boolean isTimeToCapture()
    {
        Date current = new Date();
        return current.getHours() >= 18 && current.getHours() <= 19;
    }

}
