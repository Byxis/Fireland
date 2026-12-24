package fr.byxis.player.intendant;

import static fr.byxis.player.intendant.menu.MenuEssaim.openEssaimMenu;
import static fr.byxis.player.intendant.menu.MenuIntendant.openIntendant;
import static fr.byxis.player.primes.PrimeEvent.addPrime;

import fr.byxis.faction.FactionLink;
import fr.byxis.faction.zone.ZoneConfigFileManager;
import fr.byxis.faction.zone.zoneclass.FactionZoneInformation;
import fr.byxis.fireland.Fireland;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.Perk;
import fr.byxis.fireland.utilities.*;
import fr.byxis.player.intendant.menu.*;
import java.math.BigDecimal;
import java.util.List;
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
                        MenuPrime.openPrime(main, p);
                    }
                }
            }
            else if (inv.getTitle().contains("Zones"))
            {

                /** Click check **/
                InventoryUtilities.clickManager(e);

                ItemStack itemclicked = e.getCurrentItem();
                if (itemclicked == null)
                {
                    return;
                }

                /** Click check **/

                if (itemclicked.getType().toString().endsWith("_BANNER"))
                {
                    Faction faction = FactionLink.factionOf(p).orElse(null);
                    if (faction == null)
                    {
                        return;
                    }
                    List<FactionZoneInformation> list = main.getZoneManager().getFactionData(faction.name());
                    FactionZoneInformation zoneinfo = null;
                    for (FactionZoneInformation fz : list)
                    {
                        if (itemclicked.getItemMeta().getDisplayName().contains(fz.getFormattedName()))
                        {
                            zoneinfo = fz;
                            break;
                        }
                    }
                    if (zoneinfo != null && zoneinfo.getClaimedAt() != null && faction.owns(Perk.ZONE_TELEPORT)
                            && !main.getHashMapManager().isTeleporting(p.getUniqueId()))
                    {
                        ZoneConfigFileManager configManager = new ZoneConfigFileManager(main);
                        configManager.notSafeSetup();
                        Location loc = new Location(Bukkit.getWorld("world"),
                                configManager.getConfig().getDouble("zone." + zoneinfo.getZoneName() + ".teleportation.x"),
                                configManager.getConfig().getDouble("zone." + zoneinfo.getZoneName() + ".teleportation.y"),
                                configManager.getConfig().getDouble("zone." + zoneinfo.getZoneName() + ".teleportation.z"));

                        InGameUtilities.teleportPlayer(p, loc, 15, "gun.hub.helico", 3600);
                    }
                }

                if (itemclicked.getType() == Material.RED_STAINED_GLASS_PANE
                        && itemclicked.getItemMeta().getDisplayName().contains("Retour au menu Faction"))
                {
                    openFaction(p);
                }
            }
            else if (inv.getTitle().equalsIgnoreCase("§4Primes"))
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
                    case PLAYER_HEAD -> {
                        MenuPrime.openPrimePlayer(main, p, 1);
                    }
                    case CHEST -> {
                        MenuPrime.openPrimeList(main, p);
                    }
                }
            }
            else if (inv.getTitle().equalsIgnoreCase("§4Primes: Sélectionner un joueur"))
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
                        MenuPrime.openPrime(main, p);
                    }
                    case PLAYER_HEAD -> {
                        MenuPrime.openPrimeMoney(main, p, ChatColor.stripColor(itemclicked.getItemMeta().getDisplayName()), 0);
                    }
                }
            }
            else if (inv.getTitle().equalsIgnoreCase("§4Primes: Ajouter un montant"))
            {
                /** Click check **/

                InventoryUtilities.clickManager(e);

                ItemStack itemclicked = e.getCurrentItem();
                if (itemclicked == null)
                    return;

                /** Click check **/
                String player = ChatColor.stripColor(e.getClickedInventory().getItem(13).getItemMeta().getDisplayName());
                int money = Integer
                        .parseInt(ChatColor.stripColor(e.getClickedInventory().getItem(13).getItemMeta().getLore().get(0).split(" ")[1]));

                switch (itemclicked.getType())
                {
                    case RED_STAINED_GLASS_PANE -> {
                        MenuPrime.openPrimePlayer(main, p, 1);
                    }
                    case RAW_GOLD -> {
                        if (itemclicked.getItemMeta().hasCustomModelData() && itemclicked.getItemMeta().getCustomModelData() == 1)
                        {
                            if (money - 1000 > 0)
                            {
                                MenuPrime.openPrimeMoney(main, p, player, money - 1000);
                            }
                            else
                            {

                                MenuPrime.openPrimeMoney(main, p, player, 0);
                            }
                        }
                        else
                        {
                            MenuPrime.openPrimeMoney(main, p, player, money + 1000);
                        }
                    }
                    case GOLD_INGOT -> {
                        if (itemclicked.getItemMeta().hasCustomModelData() && itemclicked.getItemMeta().getCustomModelData() == 1)
                        {
                            if (money - 100 > 0)
                            {
                                MenuPrime.openPrimeMoney(main, p, player, money - 100);
                            }
                            else
                            {

                                MenuPrime.openPrimeMoney(main, p, player, 0);
                            }
                        }
                        else
                        {
                            MenuPrime.openPrimeMoney(main, p, player, money + 100);
                        }
                    }
                    case GOLD_NUGGET -> {
                        if (itemclicked.getItemMeta().hasCustomModelData() && itemclicked.getItemMeta().getCustomModelData() == 1)
                        {
                            if (money - 10 > 0)
                            {
                                MenuPrime.openPrimeMoney(main, p, player, money - 10);
                            }
                            else
                            {

                                MenuPrime.openPrimeMoney(main, p, player, 0);
                            }
                        }
                        else
                        {
                            MenuPrime.openPrimeMoney(main, p, player, money + 10);
                        }
                    }
                    case STRUCTURE_VOID, BARRIER -> {
                        if (Fireland.getEconomy().wallet().balance(p).compareTo(BigDecimal.valueOf(money)) >= 0)
                        {
                            if (money > 0)
                            {
                                Fireland.getEconomy().wallet().pay(p, BigDecimal.valueOf(money), Reason.BOUNTY);
                                addPrime(BasicUtilities.getUuid(player), money);
                                if (Bukkit.getPlayer(player) != null && Bukkit.getPlayer(player).isOnline())
                                {
                                    InGameUtilities.sendPlayerError(Bukkit.getPlayer(player),
                                            "Une prime de " + money + "$ vous a été attribuée.");
                                }
                                InGameUtilities.sendPlayerSucces(p, "Une prime de " + money + "$ a été attribuée à " + player + ".");
                            }
                            else
                            {
                                InGameUtilities.sendPlayerError(p, "Vous ne pouvez pas mettre une prime de 0$.");
                            }
                        }
                    }
                }
            }
            else if (inv.getTitle().equalsIgnoreCase("§4Primes disponibles"))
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
                        MenuPrime.openPrime(main, p);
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
