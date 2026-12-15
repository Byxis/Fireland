package fr.byxis.player.workshop;

import static fr.byxis.fireland.common.message.Placeholders.number;
import static fr.byxis.fireland.utilities.BasicUtilities.generateInt;

import fr.byxis.fireland.Fireland;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.token.Purchase;
import fr.byxis.fireland.progression.quest.QuestAction;
import fr.byxis.fireland.utilities.InGameUtilities;
import fr.byxis.fireland.utilities.PermissionUtilities;
import fr.byxis.fireland.utilities.QuietConsole;
import fr.byxis.player.workshop.recycler.RecyclerFunction;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.permissions.PermissionAttachmentInfo;

public class WorkshopManagerEvent implements Listener
{

    private final Fireland main;

    public WorkshopManagerEvent(Fireland _main)
    {
        this.main = _main;
        WorkshopFunction workshopFunction = new WorkshopFunction(main, null);
        workshopFunction.initializeDatabase();
    }

    @EventHandler
    public void playerUseRecipe(final PlayerInteractEvent e)
    {
        if ((e.getAction().equals(Action.RIGHT_CLICK_BLOCK) || e.getAction().equals(Action.RIGHT_CLICK_AIR))
                && (e.getItem() != null && e.getItem().getType() != Material.AIR))
        {
            if (e.getItem().getType() == Material.PAPER)
            {
                e.setCancelled(true);
                WorkshopFunction wf = new WorkshopFunction(main, e.getPlayer());
                String name = e.getItem().getItemMeta().getDisplayName();
                name = name.replaceAll("§6", "");
                name = name.replaceAll("§e", "");
                name = name.replaceAll("§c", "");
                name = name.replaceAll("§9", "");
                name = name.replaceAll("§a", "");
                name = name.replaceAll("§l", "");
                int crafted = wf.getTimeCrafted(name, e.getPlayer().getUniqueId().toString());
                int max = wf.getCraftedTimeToLearn(name);
                if (!wf.isLearned(name, e.getPlayer().getUniqueId().toString()))
                {
                    if (crafted >= max)
                    {
                        switch (max)
                        {
                            case 1 -> Fireland.getProgression().levels().addExperience(e.getPlayer(), 20);
                            case 3 -> Fireland.getProgression().levels().addExperience(e.getPlayer(), 40);
                            case 5 -> Fireland.getProgression().levels().addExperience(e.getPlayer(), 60);
                            case 10 -> Fireland.getProgression().levels().addExperience(e.getPlayer(), 80);
                            case 20 -> Fireland.getProgression().levels().addExperience(e.getPlayer(), 100);
                        }
                        e.getPlayer().playSound(e.getPlayer().getLocation(), "minecraft:entity.player.levelup", 1, 1);
                        wf.learnRecipe(name, e.getPlayer().getUniqueId().toString());
                        e.getItem().setAmount(e.getItem().getAmount() - 1);

                        e.getPlayer().sendMessage("§aVous avez appris le plan : " + name);
                    }
                    else
                    {
                        e.getPlayer().sendMessage(
                                "§cVous devez construire encore " + (max - crafted) + " fois ce plan avant de pouvoir l'apprendre !");
                    }
                }
                else
                {
                    e.getPlayer().sendMessage("§CVous connaissez déjà ce plan !");
                }
            }
        }
    }

    @EventHandler
    public void playerOpenCraftMenu(PlayerInteractEntityEvent e)
    {
        if (e.getRightClicked() instanceof Villager && e.getRightClicked().getName().contains("Atelier"))
        {
            WorkshopFunction wf = new WorkshopFunction(main, e.getPlayer());
            wf.openCraftMenu(e.getPlayer(), 1);
        }
    }

    public int getNbrOfMaxCrafting(Player player)
    {
        int craftLimit = 0;
        for (PermissionAttachmentInfo perm : player.getEffectivePermissions())
        {
            String permString = perm.getPermission();
            if (permString.startsWith("fireland.workshop.craftlimit."))
            {
                String[] amount = permString.split("\\.");
                if (Integer.parseInt(amount[3]) > craftLimit)
                {
                    craftLimit = Integer.parseInt(amount[3]) - 1;
                }
            }
        }
        return craftLimit;
    }

    @EventHandler
    public void playerOpenCraftMenuFromAtelier(PlayerInteractEvent e)
    {
        if (e.getClickedBlock() != null)
        {
            if (e.getClickedBlock().getType() == Material.BEEHIVE)
            {
                Player p = e.getPlayer();
                WorkshopFunction wf = new WorkshopFunction(main, p);
                wf.openWorkshop(p);
            }
        }
    }

    @EventHandler
    public void playerInteractionOnInv(InventoryClickEvent e)
    {
        if (e.getView().getTitle().contains("Atelier"))
        {
            e.setCancelled(true);
            ItemStack itemclicked = e.getCurrentItem();
            if (itemclicked == null)
            {
                return;
            }
            Player p = (Player) e.getView().getPlayer();
            WorkshopFunction wf = new WorkshopFunction(main, p);
            int[] craftItems = wf.getCraftItems(p);
            if (itemclicked.getType() == Material.RED_STAINED_GLASS_PANE || itemclicked.getType() == Material.LIME_STAINED_GLASS_PANE)
            {
                int page = wf.getInvPageMax(e.getView());
                int next = wf.getItemCurrentPage(itemclicked);
                int max = wf.getItemMaxPage(itemclicked);
                if (next != (max + 1))
                {
                    wf.openCraftMenu(p, next);
                }
            }
            else if (itemclicked.getType() != Material.WHITE_STAINED_GLASS_PANE)
            {
                int max = getNbrOfMaxCrafting(p);
                if (wf.getNbrOfItemCrafting(p.getUniqueId().toString()) > max)
                {
                    p.sendMessage("§cVous avez atteint votre limite de craft qui est de " + max + " !");
                    return;
                }

                WorkshopItemClass craftable = wf.getACraftableItem(p, p.getUniqueId().toString(), craftItems[0], craftItems[1],
                        craftItems[2], itemclicked.getItemMeta().getDisplayName().replaceAll("§[a-zA-Z0-9]", ""));
                if (craftable != null)
                {
                    int page = wf.getInvPageCurrent(e.getView());
                    wf.craftItem(p, craftable);
                    wf.openCraftMenu(p, page);
                }
            }
        }
        else if (e.getView().getTitle().contains("Attente"))
        {
            e.setCancelled(true);
            ItemStack itemclicked = e.getCurrentItem();
            if (itemclicked == null)
            {
                return;
            }
            Player p = (Player) e.getView().getPlayer();
            WorkshopFunction wf = new WorkshopFunction(main, p);
            if (itemclicked.getType() == Material.RED_STAINED_GLASS_PANE || itemclicked.getType() == Material.LIME_STAINED_GLASS_PANE)
            {
                int next = wf.getItemCurrentPage(itemclicked);
                int max = wf.getItemMaxPage(itemclicked);
                if (next != (max + 1))
                {
                    wf.openCraftingMenu(p, next);
                }
            }
            else if (itemclicked.getType() != Material.WHITE_STAINED_GLASS_PANE)
            {
                Timestamp time = new Timestamp(System.currentTimeMillis());
                ArrayList<WorkshopCraftingItemClass> items = wf.getAllCraftingItems(p, p.getUniqueId().toString());
                if (p.getInventory().firstEmpty() == -1)
                    return;
                for (WorkshopCraftingItemClass item : items)
                {
                    if (itemclicked.getItemMeta().getDisplayName().replaceAll("§7", "").equalsIgnoreCase(item.getItemName())
                            && itemclicked.getItemMeta().getLore().get(2).contains(item.getCreationDate().toString()))
                    {
                        if (item.getFinishDate().before(time))
                        {
                            if (!wf.isBreakable(item, p.getUniqueId().toString()))
                            {
                                InGameUtilities.playPlayerSound(p, "block.anvil.use", SoundCategory.AMBIENT, 1, 1);
                                wf.removeFromQueue(item, p.getUniqueId().toString());
                                if (item.getCommand().contains("wm give"))
                                {
                                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                                            item.getCommand().replaceAll("Player", ((Player) e.getView().getPlayer()).getName()));
                                }
                                else
                                {
                                    PermissionUtilities.commandExecutor(p,
                                            item.getCommand().replaceAll("Player", ((Player) e.getView().getPlayer()).getName()), "*");
                                }
                                wf.openCraftingMenu(p, wf.getInvPageCurrent(e.getView()));
                                wf.craftItemNbr(item.getPlanName(), p.getUniqueId().toString(), 1);
                                Fireland.getProgression().quests().record(p, new QuestAction.Craft(1));
                            }
                            else
                            {
                                int rd = generateInt(0, 101);
                                if (rd <= 10)
                                {
                                    InGameUtilities.playPlayerSound(p, "block.anvil.destroy", SoundCategory.AMBIENT, 1, 1);
                                    p.sendMessage("§cPas de chance ! Votre item s'est cassé pendant la fabrication...");
                                    wf.removeFromQueue(item, p.getUniqueId().toString());
                                }
                                else
                                {
                                    InGameUtilities.playPlayerSound(p, "block.anvil.use", SoundCategory.AMBIENT, 1, 1);
                                    wf.removeFromQueue(item, p.getUniqueId().toString());
                                    if (item.getCommand().contains("wm give"))
                                    {
                                        QuietConsole.run(
                                                item.getCommand().replaceAll("Player", ((Player) e.getView().getPlayer()).getName()));
                                    }
                                    else
                                    {
                                        PermissionUtilities.commandExecutor(p,
                                                item.getCommand().replaceAll("Player", ((Player) e.getView().getPlayer()).getName()), "*");
                                    }
                                    wf.openCraftingMenu(p, wf.getInvPageCurrent(e.getView()));
                                    wf.craftItemNbr(item.getPlanName(), p.getUniqueId().toString(), 1);
                                    Fireland.getProgression().quests().record(p, new QuestAction.Craft(1));
                                }
                            }
                        }
                        else
                        {
                            speedUp(p, item);
                        }
                        break;
                    }
                }
            }
        }
        else if (e.getView().getTitle().contains("Plan de travail") && e.getCurrentItem() != null)
        {
            e.setCancelled(true);
            if (e.getCurrentItem().getType() == Material.CHEST)
            {
                PermissionUtilities.commandExecutor((Player) e.getView().getPlayer(), "ws craftinggui",
                        "fireland.command.workshop.craftinggui");
            }
            else if (e.getCurrentItem().getType() == Material.ANVIL)
            {
                PermissionUtilities.commandExecutor((Player) e.getView().getPlayer(), "ws gui", "fireland.command.workshop.gui");
            }
            else if (e.getCurrentItem().getType() == Material.NETHERITE_SCRAP)
            {
                PermissionUtilities.commandExecutor((Player) e.getView().getPlayer(), "ws recycler", "fireland.command.workshop.recycler");
            }
        }
        else if (e.getView().getTitle().contains("Recycleur"))
        {
            if (e.getCurrentItem() != null)
            {
                ItemStack i = e.getCurrentItem();
                if (i.getType() == Material.BOOK || i.getType() == Material.WHITE_STAINED_GLASS_PANE)
                {
                    e.setCancelled(true);
                }
                else if (i.getType() == Material.RED_STAINED_GLASS_PANE)
                {
                    Player p = (Player) e.getView().getPlayer();
                    e.setCancelled(true);
                    RecyclerFunction rf = new RecyclerFunction(main);
                    rf.recycle(e.getView(), p);
                }
            }
        }
    }

    @EventHandler
    public void closeInventory(InventoryCloseEvent e)
    {
        if (e.getView().getTitle().contains("Recycleur"))
        {
            Player p = (Player) e.getPlayer();
            RecyclerFunction rf = new RecyclerFunction(main);
            rf.giveBackItem(e.getView(), p);
        }
    }

    private void speedUp(Player _player, WorkshopCraftingItemClass _item)
    {
        String operation = _player.getUniqueId() + " " + _item.getCreationDate().getTime();
        Purchase purchase = Purchase.of(WorkshopFunction.SPEED_UP_PRICE, Reason.WORKSHOP, ChatColor.stripColor(_item.getItemName())).groupedAs(operation);
        Fireland.getEconomy().cashier().charge(_player, purchase, invoice ->
        {
            WorkshopFunction workshop = new WorkshopFunction(main, _player);
            workshop.setUnbreakable(_item, _player.getUniqueId().toString());
            workshop.removeTime(_item, _player.getUniqueId().toString());
            tellSpeedUp(_player, _item);
            if (_player.getOpenInventory().getTitle().contains("Attente"))
            {
                workshop.openCraftingMenu(_player, workshop.getInvPageCurrent(_player.getOpenInventory()));
            }
        });
    }

    private static void tellSpeedUp(Player _player, WorkshopCraftingItemClass _item)
    {
        long remaining = TimeUnit.MILLISECONDS.toMinutes(_item.getFinishDate().getTime() - System.currentTimeMillis()
                + TimeUnit.MINUTES.toMillis(1) - 1) - WorkshopFunction.SPEED_UP_MINUTES;
        Fireland.getMessages().success(_player, remaining > 0 ? WorkshopMessage.SPED_UP : WorkshopMessage.READY,
                Placeholder.component("item", LegacyComponentSerializer.legacySection().deserialize(_item.getItemName())),
                number("minutes", WorkshopFunction.SPEED_UP_MINUTES), number("price", WorkshopFunction.SPEED_UP_PRICE),
                number("remaining", remaining));
    }
}
