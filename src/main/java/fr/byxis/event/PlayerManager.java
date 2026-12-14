package fr.byxis.event;

import fr.byxis.fireland.Fireland;
import fr.byxis.fireland.progression.nation.Nation;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerManager implements Listener
{

    private Fireland main;

    public PlayerManager(Fireland _main)
    {
        this.main = _main;
    }

    @EventHandler
    public void onRightClick(PlayerInteractAtEntityEvent e)
    {
        if (e.getRightClicked() instanceof Player interacted && !e.getRightClicked().getName().contains("CIT-"))
        {
            Player player = e.getPlayer();

            player.spigot().sendMessage(ChatMessageType.ACTION_BAR,
                    new TextComponent("§a" + interacted.getName() + ": §c" + Math.round(interacted.getHealth()) + "❤"));
        }
    }

    @EventHandler
    public void playerDestroyItemframe(EntityDamageByEntityEvent e)
    {
        if (e.getEntity() instanceof ItemFrame)
        {
            if (e.getDamager() instanceof Player p && p.getGameMode() != GameMode.CREATIVE)
            {
                e.setCancelled(true);
            }
        }
    }

    @EventHandler
    private void playerQuit(PlayerQuitEvent e)
    {
        main.getHashMapManager().removeTeleporting(e.getPlayer().getUniqueId());
    }

    @EventHandler
    private void playerPickup(EntityPickupItemEvent e)
    {
        if (e.getEntity() instanceof Player p && !p.isOp())
        {
            if (e.getItem().getItemStack().getType() == Material.IRON_DOOR)
            {
                e.setCancelled(true);
                e.getItem().remove();
            }
        }
    }

    @EventHandler
    public void firstPlayerJoin(PlayerJoinEvent e)
    {
        if (e.getPlayer().getLocation().getWorld().getName().equals("essaim"))
        {
            if (Fireland.getProgression().nations().nationOf(e.getPlayer()) == Nation.OUTCASTS)
            {
                e.getPlayer().teleport(new Location(Bukkit.getWorld("world"), 341.5, 72, -209.5));
            }
            else
            {
                e.getPlayer().teleport(new Location(Bukkit.getWorld("world"), -447.5, 65, -447.5));
            }
        }
    }
}
