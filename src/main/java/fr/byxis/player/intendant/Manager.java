package fr.byxis.player.intendant;

import fr.byxis.fireland.Fireland;
import fr.byxis.fireland.utilities.*;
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

    @EventHandler
    public void clickInventoryEvent(InventoryClickEvent e)
    {
        InventoryView inv = e.getView();
        if (e.getView().getPlayer() instanceof Player p)
        {
            if (inv.getTitle().equalsIgnoreCase("Calendrier des Essaims"))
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
                        main.getHub().openMenu(p);
                    }
                }
            }
        }
    }


}
