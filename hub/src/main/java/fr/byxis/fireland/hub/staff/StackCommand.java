package fr.byxis.fireland.hub.staff;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/**
 * The /stack command: the staff groups the same items of their inventory. The armor and the left hand do not move.
 */
public class StackCommand implements CommandProvider
{
    private final CommandSupport m_support;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     */
    public StackCommand(CommandSupport _support)
    {
        this.m_support = _support;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("stack")
                .requires(CommandSupport.requires(HubPermission.STAFF_STACK))
                .executes(context ->
                {
                    m_support.runForPlayer(context, this::group);
                    return Command.SINGLE_SUCCESS;
                })
                .build();
    }

    @Override
    public String description()
    {
        return "Group the same items of your inventory";
    }

    private void group(Player _player)
    {
        PlayerInventory inventory = _player.getInventory();
        ItemStack[] items = inventory.getStorageContents();
        long freed = findSameItems(items).stream().mapToLong(slots -> merge(items, slots)).sum();
        if (freed == 0)
        {
            m_support.messages().info(_player, HubMessage.STACK_NOTHING);
            return;
        }
        inventory.setStorageContents(items);
        m_support.messages().success(_player, HubMessage.STACK_DONE, Placeholders.number("slots", freed));
    }

    private static Collection<List<Integer>> findSameItems(ItemStack... _items)
    {
        Map<ItemStack, List<Integer>> slots = new HashMap<>();
        for (int slot = 0; slot < _items.length; slot++)
        {
            ItemStack item = _items[slot];
            if (item != null && !item.isEmpty())
            {
                slots.computeIfAbsent(item.asOne(), key -> new ArrayList<>()).add(slot);
            }
        }
        return slots.values();
    }

    private static long merge(ItemStack[] _items, List<Integer> _slots)
    {
        int size = _items[_slots.getFirst()].getMaxStackSize();
        List<Integer> amounts = StackMerger.merge(_slots.stream().map(slot -> _items[slot].getAmount()).toList(), size);
        long freed = amounts.stream().filter(amount -> amount == 0).count();
        if (freed > 0)
        {
            for (int i = 0; i < amounts.size(); i++)
            {
                int slot = _slots.get(i);
                _items[slot] = amounts.get(i) == 0 ? null : _items[slot].asQuantity(amounts.get(i));
            }
        }
        return freed;
    }
}
