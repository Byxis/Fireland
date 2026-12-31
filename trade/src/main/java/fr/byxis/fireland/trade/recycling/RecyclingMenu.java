package fr.byxis.fireland.trade.recycling;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.trade.TradeMessage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Open the recycler, and recycle what its chest holds when it closes. A weapon needs a confirmation. Whatever is not recycled
 * goes back to the player, also when the player leaves.
 */
public class RecyclingMenu implements Listener
{
    private static final int CONFIRM_ROWS = 3;
    private static final int YES_SLOT = 11;
    private static final int NO_SLOT = 15;

    private final Recycler m_recycler;
    private final Messages m_messages;
    private final Consumer<Runnable> m_nextTick;
    private final Map<UUID, List<ItemStack>> m_waiting = new HashMap<>();

    /**
     * Create the menu.
     *
     * @param _recycler the rules of the recycling
     * @param _messages the texts
     * @param _nextTick runs a task at the next tick, because an inventory cannot open while another closes
     */
    public RecyclingMenu(Recycler _recycler, Messages _messages, Consumer<Runnable> _nextTick)
    {
        this.m_recycler = _recycler;
        this.m_messages = _messages;
        this.m_nextTick = _nextTick;
    }

    /**
     * Open an empty recycler.
     *
     * @param _player the player
     */
    public void open(Player _player)
    {
        _player.openInventory(new RecyclingChest(m_messages.text(_player, TradeMessage.RECYCLING_TITLE)).getInventory());
    }

    /**
     * Recycle the items of a chest that closes, or ask first if a weapon is among them.
     *
     * @param _event the closing
     */
    @EventHandler
    public void onClose(InventoryCloseEvent _event)
    {
        if (!(_event.getPlayer() instanceof Player player))
        {
            return;
        }
        if (_event.getInventory().getHolder() instanceof RecyclingChest chest)
        {
            List<ItemStack> items = chest.empty();
            if (items.isEmpty())
            {
                return;
            }
            if (_event.getReason() == InventoryCloseEvent.Reason.DISCONNECT || _event.getReason() == InventoryCloseEvent.Reason.DEATH)
            {
                giveBack(player, items);
                return;
            }
            if (m_recycler.needsConfirmation(items))
            {
                m_waiting.put(player.getUniqueId(), items);
                m_nextTick.accept(() -> confirm(player));
                return;
            }
            recycle(player, items);
            return;
        }
        List<ItemStack> waiting = m_waiting.remove(player.getUniqueId());
        if (waiting != null && _event.getInventory().getHolder() instanceof Menu)
        {
            giveBack(player, waiting);
            m_messages.info(player, TradeMessage.RECYCLING_GIVEN_BACK);
        }
        else if (waiting != null)
        {
            m_waiting.put(player.getUniqueId(), waiting);
        }
    }

    private void confirm(Player _player)
    {
        if (!_player.isOnline())
        {
            List<ItemStack> waiting = m_waiting.remove(_player.getUniqueId());
            if (waiting != null)
            {
                giveBack(_player, waiting);
            }
            return;
        }
        Menu menu = new Menu(m_messages.text(_player, TradeMessage.RECYCLING_CONFIRM_TITLE), CONFIRM_ROWS);
        menu.set(YES_SLOT, new MenuButton(MenuIcon.of(Material.LIME_CONCRETE,
                m_messages.text(_player, TradeMessage.RECYCLING_CONFIRM_YES)), click ->
                {
                    List<ItemStack> items = m_waiting.remove(click.player().getUniqueId());
                    click.player().closeInventory();
                    if (items != null)
                    {
                        recycle(click.player(), items);
                    }
                }));
        menu.set(NO_SLOT, new MenuButton(MenuIcon.of(Material.RED_CONCRETE,
                m_messages.text(_player, TradeMessage.RECYCLING_CONFIRM_NO)), click -> click.player().closeInventory()));
        menu.open(_player);
    }

    private void recycle(Player _player, List<ItemStack> _items)
    {
        if (m_recycler.recycle(_player, _items))
        {
            m_messages.success(_player, TradeMessage.RECYCLING_DONE);
            return;
        }
        giveBack(_player, _items);
        m_messages.error(_player, TradeMessage.RECYCLING_NO_SPACE);
    }

    private static void giveBack(Player _player, List<ItemStack> _items)
    {
        _player.getInventory().addItem(_items.toArray(ItemStack[]::new)).values()
                .forEach(item -> _player.getWorld().dropItemNaturally(_player.getLocation(), item));
    }
}
