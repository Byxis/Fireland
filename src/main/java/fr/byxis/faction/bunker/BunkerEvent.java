package fr.byxis.faction.bunker;

import static fr.byxis.fireland.utilities.BasicUtilities.getUuid;
import static fr.byxis.player.intendant.menu.MenuBunker.*;

import fr.byxis.faction.faction.FactionFunctions;
import fr.byxis.faction.faction.FactionInformation;
import fr.byxis.faction.faction.FactionPlayerInformation;
import fr.byxis.fireland.Fireland;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.token.Invoice;
import fr.byxis.fireland.economy.token.Purchase;
import fr.byxis.fireland.utilities.InGameUtilities;
import fr.byxis.fireland.utilities.InventoryUtilities;
import net.md_5.bungee.api.chat.ClickEvent;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.inventory.ItemStack;

public class BunkerEvent implements Listener
{
    private final Fireland main;

    public BunkerEvent(Fireland _main)
    {
        this.main = _main;
    }

    @EventHandler
    public void playerInteraction(PlayerInteractEvent e)
    {
        if ((!e.getPlayer().getWorld().getName().equalsIgnoreCase("bunker")) || e.getClickedBlock() == null
                || e.getAction() == Action.LEFT_CLICK_BLOCK)
            return;

        switch (e.getClickedBlock().getType())
        {
            case DEAD_HORN_CORAL_WALL_FAN -> openBunker(main, e.getPlayer());
            case SMOKER -> {
                e.setCancelled(true);
                openBunkerFood(main, e.getPlayer());
            }
            case SMITHING_TABLE -> {
                e.setCancelled(true);
                openBunkerMechanic(main, e.getPlayer());
            }
            case BREWING_STAND -> {
                e.setCancelled(true);
                openBunkerAlchemy(main, e.getPlayer());
            }
            case CHEST -> {
                e.setCancelled(true);
                openBunkerChest(main, e.getPlayer());
            }
        }
    }

    @EventHandler
    public void playerClick(InventoryClickEvent e)
    {
        if (!e.getView().getPlayer().getWorld().getName().equalsIgnoreCase("bunker"))
            return;

        Player p = (Player) e.getView().getPlayer();

        if (e.getView().getTitle().contains("Menu du Bunker"))
        {
            /** Click check **/
            InventoryUtilities.clickManager(e);

            ItemStack itemclicked = e.getCurrentItem();
            if (itemclicked == null)
                return;

            /** Click check **/
            if (e.getCurrentItem().getType() == Material.BARRIER)
            {
                BunkerClass bk = main.getBunkerManager().findBunkerEnteredByPlayer(p.getName());
                if (bk != null)
                    bk.leave(p);
                else
                    p.teleport(new Location(Bukkit.getWorld("world"), -447.5, 65, -447.5));
            }
            else if (e.getCurrentItem().getType() == Material.MAP)
            {
                openInviteBunker(main, p, 1);
            }
            else if (e.getCurrentItem().getType() == Material.RABBIT_HIDE)
            {
                FactionFunctions ff = new FactionFunctions(main, p);
                FactionPlayerInformation pInfos = ff.getInformationOfPlayerInAFaction(p.getUniqueId(), p.getName());
                FactionInformation infos = ff.getFactionInfo(pInfos.getFactionName());

                if (infos != null && pInfos != null && pInfos.getRole() == 2)
                {
                    openBunkerSkin(main, p);
                }
            }
            else if (e.getCurrentItem().getType() == Material.ANVIL)
            {
                BunkerClass bk = main.getBunkerManager().findBunkerEnteredByPlayer(p.getName());
                FactionFunctions ff = new FactionFunctions(main, p);
                FactionPlayerInformation pInfos = ff.getInformationOfPlayerInAFaction(p.getUniqueId(), p.getName());
                FactionInformation infos = ff.getFactionInfo(pInfos.getFactionName());

                if (infos != null && pInfos != null && pInfos.getRole() == 2)
                {
                    if (bk.getAmeliorationFactionLevel() <= infos.getCurrentUpgrade())
                    {
                        if (infos.getCurrentMoney() >= bk.getAmeliorationPriceMoney())
                        {
                            upgradeBunker(p, bk, infos.getName());
                        }
                        else
                        {
                            InGameUtilities.sendPlayerError(p, "La faction n'a pas les fonds pour améliorer le bunker.");
                        }
                    }
                    else
                    {
                        InGameUtilities.sendPlayerError(p,
                                "Le niveau de la faction est trop bas pour améliorer le bunker, cela nécessite le niveau "
                                        + bk.getAmeliorationFactionLevel() + ".");
                    }
                }
            }
        }
        else if (e.getView().getTitle().contains("Inviter dans votre bunker"))
        {
            /** Click check **/
            InventoryUtilities.clickManager(e);

            ItemStack itemclicked = e.getCurrentItem();
            if (itemclicked == null)
                return;

            /** Click check **/
            if (e.getCurrentItem().getType() == Material.PLAYER_HEAD)
            {
                String name = e.getCurrentItem().getItemMeta().getDisplayName();
                BunkerClass bk = main.getBunkerManager().findBunkerEnteredByPlayer(p.getName());
                Player invitee = Bukkit.getPlayer(getUuid(ChatColor.stripColor(name.split(" ")[1])));
                if (invitee != null && bk != null && invitee.isOnline())
                {
                    if (!bk.isInvited(invitee))
                    {
                        InGameUtilities.sendPlayerSucces(p, "Le joueur " + invitee.getName() + " a bien été invité !");
                        InGameUtilities.sendInteractivePlayerMessage(invitee,
                                "Vous avez été invité par " + p.getName() + " dans le bunker de " + bk.getName()
                                        + ", pour rejoindre, cliquez sur ce message ou " + "tapez §d/bunker join " + bk.getName()
                                        + "§r§7 tout en étant dans une safe zone.",
                                "/bunker join " + bk.getName(), "§dCliquez ici pour vous téléporter", ClickEvent.Action.RUN_COMMAND);
                        bk.invite(p, invitee);
                    }
                    else
                    {
                        InGameUtilities.sendPlayerError(p, "Le joueur a déjà été invité !");
                    }
                }
            }
            else if (e.getCurrentItem().getType() == Material.RED_STAINED_GLASS_PANE)
            {
                e.setCancelled(true);
                openBunker(main, p);
            }
        }
        else if (e.getView().getTitle().contains("Nourriture du bunker"))
        {
            /** Click check **/
            InventoryUtilities.clickManager(e);

            ItemStack itemclicked = e.getCurrentItem();
            if (itemclicked == null)
                return;

            /** Click check **/
            if (e.getCurrentItem().getType() == Material.COOKED_BEEF)
            {
                BunkerClass bk = main.getBunkerManager().findBunkerEnteredByPlayer(p.getName());
                if (bk != null)
                {
                    bk.claimFood(p);
                    openBunkerFood(main, p);
                }
            }
        }
        else if (e.getView().getTitle().contains("Atelier du bunker"))
        {
            /** Click check **/
            InventoryUtilities.clickManager(e);

            ItemStack itemclicked = e.getCurrentItem();
            if (itemclicked == null)
                return;

            /** Click check **/
            BunkerClass bk = main.getBunkerManager().findBunkerEnteredByPlayer(p.getName());
            if (bk != null)
            {
                switch (e.getCurrentItem().getType())
                {
                    case NETHERITE_SCRAP -> {
                        bk.claimScrap(p);
                        openBunkerMechanic(main, p);
                    }
                    case GUNPOWDER -> {
                        bk.claimPowder(p);
                        openBunkerMechanic(main, p);
                    }
                    case IRON_INGOT -> {
                        bk.claimRepairKit(p);
                        openBunkerMechanic(main, p);
                    }
                    case RED_STAINED_GLASS_PANE -> p.closeInventory();
                }
            }
        }
        else if (e.getView().getTitle().contains("Atelier d'Alchimie du bunker"))
        {
            /** Click check **/
            InventoryUtilities.clickManager(e);

            ItemStack itemclicked = e.getCurrentItem();
            if (itemclicked == null)
                return;

            /** Click check **/
            BunkerClass bk = main.getBunkerManager().findBunkerEnteredByPlayer(p.getName());
            if (bk != null)
            {
                switch (e.getCurrentItem().getType())
                {
                    case HONEYCOMB -> {
                        bk.claimMeds(p);
                        openBunkerAlchemy(main, p);
                    }
                    case WHEAT_SEEDS -> {
                        if (e.getCurrentItem().getItemMeta().getCustomModelData() == 104)
                        {
                            bk.claimAntiDouleur(p);
                            openBunkerAlchemy(main, p);
                        }
                        else
                        {
                            bk.claimSerum(p);
                            openBunkerAlchemy(main, p);
                        }
                    }
                    case RED_STAINED_GLASS_PANE -> p.closeInventory();
                }
            }
        }
        else if (e.getView().getTitle().contains("Stockage du bunker"))
        {
            /** Click check **/
            InventoryUtilities.clickManager(e);

            ItemStack itemclicked = e.getCurrentItem();
            if (itemclicked == null)
                return;

            /** Click check **/
            BunkerClass bk = main.getBunkerManager().findBunkerEnteredByPlayer(p.getName());
            if (bk != null)
            {
                switch (e.getCurrentItem().getType())
                {
                    case RED_STAINED_GLASS_PANE -> {
                        p.closeInventory();
                    }
                    case CHEST -> {
                        String name = e.getCurrentItem().getItemMeta().getDisplayName();
                        name = ChatColor.stripColor(name);
                        String[] names = name.split(" ");
                        bk.getStorage().openStorage(p, Integer.parseInt(names[1]) - 1);
                    }
                    case BARRIER -> InGameUtilities.playPlayerSound(p, Sound.ITEM_SHIELD_BREAK, SoundCategory.AMBIENT, 1, 0);
                }
            }
        }
        else if (e.getView().getTitle().contains("Skin de Bunker"))
        {
            /** Click check **/
            InventoryUtilities.clickManager(e);

            ItemStack itemclicked = e.getCurrentItem();
            if (itemclicked == null)
                return;

            /** Click check **/
            BunkerClass bk = main.getBunkerManager().findBunkerEnteredByPlayer(p.getName());
            if (bk != null)
            {
                if (e.getCurrentItem().getType() == Material.RED_STAINED_GLASS_PANE)
                {
                    openBunker(main, p);
                }
                else if (main.getBunkerManager().getBunkerSkins().containsKey(e.getCurrentItem().getType()))
                {
                    if (p.hasPermission(
                            "fireland.bunker.skin." + main.getBunkerManager().getBunkerSkins().get(e.getCurrentItem().getType())[1]))
                    {
                        bk.changeSkin(p, main.getBunkerManager().getBunkerSkins().get(e.getCurrentItem().getType())[1]);
                    }
                }
            }
        }
        else if (e.getView().getTitle().contains("Stockage ") && e.getView().getTitle().contains(" du bunker"))
        {
            /** Click check **/
            if (e.getClick().isKeyboardClick() && e.getView().getPlayer().getInventory().getItem(e.getHotbarButton()) != null)
                e.setCancelled(true);

            /** Click check **/
            if (e.getCurrentItem() == null)
                return;
            if (e.getCurrentItem().getType() == Material.RED_STAINED_GLASS_PANE)
            {
                e.setCancelled(true);
                openBunkerChest(main, p);
            }
            else if (e.getCurrentItem().getType() == Material.WHITE_STAINED_GLASS_PANE)
            {
                e.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void playerLeave(PlayerQuitEvent e)
    {
        Player p = e.getPlayer();
        BunkerClass bk = main.getBunkerManager().findBunkerEnteredByPlayer(p.getName());
        if (bk != null)
        {
            bk.leave(p);
        }
    }

    @EventHandler
    public void onPluginDisable(PluginDisableEvent e)
    {
        if (e.getPlugin().equals(main))
        {
            for (Player p : Bukkit.getOnlinePlayers())
            {
                BunkerClass bk = main.getBunkerManager().findBunkerEnteredByPlayer(p.getName());
                if (bk != null)
                {
                    bk.leave(p);
                }
            }
        }
    }

    @EventHandler
    public void playerQuitInventory(InventoryCloseEvent e)
    {
        if (e.getView().getTitle().contains("Stockage du bunker"))
        {
            InGameUtilities.playPlayerSound((Player) e.getPlayer(), Sound.BLOCK_CHEST_CLOSE, SoundCategory.BLOCKS, 1, 1);
        }
    }

    private void upgradeBunker(Player _player, BunkerClass _bunker, String _faction)
    {
        int tokens = _bunker.getAmeliorationPriceJetons();
        int money = _bunker.getAmeliorationPriceMoney();
        if (tokens <= 0)
        {
            finishUpgrade(_player, _bunker, _faction, money);
            return;
        }
        Purchase purchase = Purchase.of(tokens, Reason.BUNKER, _faction + ", " + (_bunker.getBunkerLevel() + 1));
        Fireland.getEconomy().cashier().charge(_player, purchase, invoice ->
        {
            if (!finishUpgrade(_player, _bunker, _faction, money))
            {
                refund(_player, invoice);
            }
        });
    }

    private boolean finishUpgrade(Player _player, BunkerClass _bunker, String _faction, int _money)
    {
        FactionFunctions functions = new FactionFunctions(main, _player);
        if (!functions.take(_faction, _money))
        {
            InGameUtilities.sendPlayerError(_player, "La faction n'a pas les fonds pour améliorer le bunker.");
            return false;
        }
        functions.sendFactionPlayer(_faction, "Le bunker de votre faction a été amélioré !");
        _bunker.upgrade();
        return true;
    }

    private static void refund(Player _player, Invoice _invoice)
    {
        Fireland.getEconomy().tokens().refund(_player.getUniqueId(), -_invoice.amount(), _invoice.number());
    }
}
