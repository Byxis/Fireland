package fr.byxis.player.intendant;

import static fr.byxis.player.intendant.menu.MenuEssaim.openEssaimMenu;
import static fr.byxis.player.intendant.menu.MenuIntendant.openIntendant;

import fr.byxis.fireland.Fireland;
import fr.byxis.fireland.utilities.*;
import fr.byxis.player.intendant.menu.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;

public class Manager implements Listener
{

    private final Fireland main;

    public Manager(Fireland _main)
    {
        this.main = _main;
    }

    private void openFaction(Player _player)
    {
        Fireland.getFactions().menu().open(_player, click -> openIntendant(main, click.player()));
    }

    @EventHandler
    public void clickInventoryEvent(InventoryClickEvent e)
    {
        InventoryView inv = e.getView();
        if (e.getView().getPlayer() instanceof Player p)
        {
            if (inv.getTitle().contains("Intendant"))
            {
                /** Click check **/
                InventoryUtilities.clickManager(e);

                ItemStack itemclicked = e.getCurrentItem();
                if (itemclicked == null)
                {
                    return;
                }

                /** Click check **/

                switch (itemclicked.getType())
                {
                    case EMERALD -> {
                        PermissionUtilities.commandExecutor(p, "ah", "crazyauctions.access");
                        InGameUtilities.playPlayerSound(p, "ui.button.click", SoundCategory.BLOCKS, 1, 2);
                    }
                    case NETHERITE_SWORD -> {
                        openFaction(p);
                    }
                    case FIREWORK_ROCKET -> {
                        Fireland.getEconomy().boosterMenu().openShop(p, click -> openIntendant(main, click.player()));
                    }
                    case BELL -> {
                        Fireland.getProgression().questMenu().open(p, click -> openIntendant(main, click.player()));
                    }
                    case NETHER_STAR -> {
                        // TODO: Succès
                    }
                    case WHITE_BANNER, BLACK_BANNER -> {
                        Fireland.getProgression().levelMenu().open(p, click -> openIntendant(main, click.player()));
                    }
                    case DEAD_FIRE_CORAL -> {
                        openEssaimMenu(main, p);
                    }
                    case PLAYER_HEAD -> {
                        Fireland.getBounties().menu().open(p, click -> openIntendant(main, click.player()));
                    }
                }
            }
            else if (inv.getTitle().equalsIgnoreCase("Calendrier des Essaims"))
            {
                /** Click check **/

                InventoryUtilities.clickManager(e);

                ItemStack itemclicked = e.getCurrentItem();
                if (itemclicked == null)
                    return;

                /** Click check **/

                switch (itemclicked.getType())
                {
                    case RED_STAINED_GLASS_PANE -> {
                        openIntendant(main, p);
                    }
                }
            }
        }
    }


}
