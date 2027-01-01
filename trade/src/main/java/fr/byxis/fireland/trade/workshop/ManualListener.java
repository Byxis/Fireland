package fr.byxis.fireland.trade.workshop;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.trade.TradeMessage;
import org.bukkit.block.Block;
import org.bukkit.block.data.Openable;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/**
 * Reads the manual that a player holds when they right click, unless they click on something that opens.
 */
public class ManualListener implements Listener
{
    private final Workshop m_workshop;
    private final ItemCatalog m_catalog;
    private final Messages m_messages;

    /**
     * Create the listener.
     *
     * @param _workshop the workshop
     * @param _catalog  recognizes the manuals
     * @param _messages the texts
     */
    public ManualListener(Workshop _workshop, ItemCatalog _catalog, Messages _messages)
    {
        this.m_workshop = _workshop;
        this.m_catalog = _catalog;
        this.m_messages = _messages;
    }

    /**
     * Read a manual.
     *
     * @param _event the click
     */
    @EventHandler
    public void onClick(PlayerInteractEvent _event)
    {
        ItemStack item = _event.getItem();
        EquipmentSlot hand = _event.getHand();
        if (item == null || hand == null || !_event.getAction().isRightClick() || opens(_event))
        {
            return;
        }
        m_catalog.identify(item).flatMap(Manual::of).ifPresent(manual ->
        {
            _event.setUseItemInHand(Event.Result.DENY);
            read(_event.getPlayer(), manual, hand);
        });
    }

    private void read(Player _player, Manual _manual, EquipmentSlot _hand)
    {
        if (m_workshop.read(_player, _manual, _hand) == CraftResult.MANUAL_READ)
        {
            m_messages.success(_player, TradeMessage.MANUAL_READ, number("count", m_workshop.limitOf(_player)));
            return;
        }
        m_messages.error(_player, TradeMessage.MANUAL_ALREADY_READ);
    }

    private static boolean opens(PlayerInteractEvent _event)
    {
        Block block = _event.getClickedBlock();
        return _event.getAction() == Action.RIGHT_CLICK_BLOCK && block != null
                && (block.getState() instanceof InventoryHolder || block.getBlockData() instanceof Openable);
    }
}
