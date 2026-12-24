package fr.byxis.event;

import fr.byxis.fireland.Fireland;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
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
    private void playerQuit(PlayerQuitEvent e)
    {
        main.getHashMapManager().removeTeleporting(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void firstPlayerJoin(PlayerJoinEvent e)
    {
        if (e.getPlayer().getLocation().getWorld().getName().equals("essaim"))
        {
            e.getPlayer().teleport(Fireland.getWorld().respawnPointOf(e.getPlayer()));
        }
    }
}
